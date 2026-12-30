package com.tourism.ai.geo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 高德 Web 服务实现（ADR-006 + 外部数据接入设计）：
 * - Key 走环境变量 AMAP_KEY；没配 Key 时全部走降级（不抛异常，不让整条链路 500）；
 * - Redis 缓存地理编码 30 天 / 路线 7 天 / 天气 30 分钟 / POI 1 天，保护配额；
 * - 所有失败都返回 null / 空 / fallback 并 log.warn，由调用方标注数据来源。
 */
@Component
public class AmapGeoProvider implements GeoProvider {

    private static final Logger log = LoggerFactory.getLogger(AmapGeoProvider.class);
    private static final String BASE = "https://restapi.amap.com/v3";

    @Value("${ai.amap-key:}")
    private String amapKey;

    private final StringRedisTemplate redis;
    private final ObjectMapper om = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();

    public AmapGeoProvider(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private boolean hasKey() {
        return amapKey != null && !amapKey.isBlank();
    }

    private String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    private JsonNode getJson(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6)).GET().build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return om.readTree(resp.body());
        } catch (Exception e) {
            log.warn("高德请求失败 {}: {}", url.replaceAll("key=[^&]+", "key=***"), e.getMessage());
            return null;
        }
    }

    private static boolean ok(JsonNode n) {
        return n != null && "1".equals(n.path("status").asText(""));
    }

    private static double parseDouble(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }

    private static int parseInt(String s) {
        try {
            return (int) Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }

    // ---------------- geocode ----------------
    @Override
    public GeoPoint geocode(String address, String city) {
        if (!hasKey() || address == null || address.isBlank()) {
            return null;
        }
        String cacheKey = "ai:geo:geo:" + city + ":" + address;
        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null && cached.contains(",")) {
            String[] p = cached.split(",", 2);
            return new GeoPoint(parseDouble(p[0]), parseDouble(p[1]), address);
        }
        JsonNode n = getJson(BASE + "/geocode/geo?address=" + enc(address) + "&city=" + enc(city == null ? "" : city) + "&key=" + amapKey);
        if (!ok(n) || !n.path("geocodes").isArray() || n.path("geocodes").size() == 0) {
            return null;
        }
        JsonNode g = n.path("geocodes").get(0);
        String loc = g.path("location").asText("");
        String[] p = loc.split(",");
        if (p.length != 2) {
            return null;
        }
        Double lng = parseDouble(p[0]), lat = parseDouble(p[1]);
        redis.opsForValue().set(cacheKey, lng + "," + lat, 30, TimeUnit.DAYS);
        return new GeoPoint(lng, lat, g.path("formatted_address").asText(address));
    }

    // ---------------- route ----------------
    @Override
    public RouteInfo route(String mode, double fromLng, double fromLat, double toLng, double toLat) {
        String m = (mode == null || mode.isBlank()) ? "WALKING" : mode.toUpperCase();
        double dx = (toLng - fromLng) * 111320 * Math.cos(Math.toRadians((fromLat + toLat) / 2));
        double dy = (toLat - fromLat) * 110540;
        int straight = (int) Math.round(Math.sqrt(dx * dx + dy * dy));
        if (!hasKey()) {
            return RouteInfo.fallback(m, straight);
        }
        String origin = fromLng + "," + fromLat, dest = toLng + "," + toLat;
        String cacheKey = "ai:geo:route:" + m + ":" + origin + ":" + dest;
        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null) {
            String[] p = cached.split(",", 3);
            if (p.length == 3) {
                return new RouteInfo(m, parseInt(p[0]), parseInt(p[1]), p[2], "");
            }
        }
        String url;
        String path;
        if ("WALKING".equals(m)) {
            url = BASE + "/direction/walking?origin=" + origin + "&destination=" + dest + "&key=" + amapKey;
            path = "route.paths";
        } else if ("DRIVING".equals(m)) {
            url = BASE + "/direction/driving?origin=" + origin + "&destination=" + dest + "&key=" + amapKey;
            path = "route.paths";
        } else {
            // 其他出行方式暂按驾车
            url = BASE + "/direction/driving?origin=" + origin + "&destination=" + dest + "&key=" + amapKey;
            path = "route.paths";
        }
        JsonNode n = getJson(url);
        if (!ok(n) || !n.path("route").path("paths").isArray() || n.path("route").path("paths").size() == 0) {
            return RouteInfo.fallback(m, straight);
        }
        JsonNode p0 = n.path("route").path("paths").get(0);
        int dist = parseInt(p0.path("distance").asText("0"));
        int dur = parseInt(p0.path("duration").asText("0"));
        redis.opsForValue().set(cacheKey, dist + "," + dur + ",amap", 7, TimeUnit.DAYS);
        return new RouteInfo(m, dist, dur, "amap", "");
    }

    // ---------------- weather ----------------
    @Override
    public List<WeatherDay> forecast(String cityCode) {
        List<WeatherDay> list = new ArrayList<>();
        if (!hasKey() || cityCode == null || cityCode.isBlank()) {
            return list;
        }
        String cacheKey = "ai:geo:weather:" + cityCode;
        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null && !cached.isBlank()) {
            try {
                JsonNode arr = om.readTree(cached);
                for (JsonNode c : arr) {
                    list.add(new WeatherDay(c.path("date").asText(), c.path("dayWeather").asText(),
                            c.path("nightWeather").asText(), c.path("dayTemp").asText(), c.path("nightTemp").asText(),
                            c.path("dayWind").asText(), "amap"));
                }
                return list;
            } catch (Exception ignore) {
                // 缓存损坏则重新拉
            }
        }
        JsonNode n = getJson(BASE + "/weather/weatherInfo?city=" + enc(cityCode) + "&extensions=all&key=" + amapKey);
        if (!ok(n) || !n.path("forecasts").isArray() || n.path("forecasts").size() == 0) {
            return list;
        }
        JsonNode casts = n.path("forecasts").get(0).path("casts");
        List<WeatherDay> fresh = new ArrayList<>();
        for (JsonNode c : casts) {
            WeatherDay d = new WeatherDay(c.path("date").asText(), c.path("dayweather").asText(),
                    c.path("nightweather").asText(), c.path("daytemp").asText(), c.path("nighttemp").asText(),
                    c.path("daywind").asText(), "amap");
            fresh.add(d);
        }
        try {
            redis.opsForValue().set(cacheKey, om.writeValueAsString(fresh), 30, TimeUnit.MINUTES);
        } catch (Exception ignore) {
            // 缓存写失败不影响返回
        }
        return fresh;
    }

    // ---------------- poi ----------------
    @Override
    public List<PoiInfo> searchPoi(String keyword, String city, double lng, double lat, int radius, int limit) {
        List<PoiInfo> list = new ArrayList<>();
        if (!hasKey()) {
            return list;
        }
        String cacheKey = "ai:geo:poi:" + city + ":" + keyword + ":" + (int) lng + ":" + (int) lat + ":" + radius + ":" + limit;
        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null && !cached.isBlank()) {
            try {
                JsonNode arr = om.readTree(cached);
                for (JsonNode p : arr) {
                    list.add(new PoiInfo(p.path("name").asText(), p.path("address").asText(), p.path("lng").asText(),
                            p.path("lat").asText(), p.path("tel").asText(), p.path("type").asText(),
                            p.path("distance").asText(), p.path("rating").asText(), p.path("cost").asText()));
                }
                return list;
            } catch (Exception ignore) {
                // ignore
            }
        }
        String url = BASE + "/place/around?location=" + lng + "," + lat + "&radius=" + radius
                + "&keywords=" + enc(keyword == null ? "" : keyword) + "&offset=" + Math.min(Math.max(limit, 1), 25)
                + "&key=" + amapKey;
        JsonNode n = getJson(url);
        if (!ok(n) || !n.path("pois").isArray()) {
            return list;
        }
        List<PoiInfo> fresh = new ArrayList<>();
        for (JsonNode p : n.path("pois")) {
            String tel = p.path("tel").isArray() ? "" : p.path("tel").asText("");
            String rating = p.path("biz_ext").path("rating").isTextual() ? p.path("biz_ext").path("rating").asText("") : "";
            String cost = p.path("biz_ext").path("cost").isTextual() ? p.path("biz_ext").path("cost").asText("") : "";
            fresh.add(new PoiInfo(p.path("name").asText(), p.path("address").asText(), p.path("location").asText("").split(",")[0],
                    p.path("location").asText("").split(",").length > 1 ? p.path("location").asText("").split(",")[1] : "",
                    tel, p.path("type").asText(), p.path("distance").asText(), rating, cost));
        }
        try {
            redis.opsForValue().set(cacheKey, om.writeValueAsString(fresh), 1, TimeUnit.DAYS);
        } catch (Exception ignore) {
            // ignore
        }
        return fresh;
    }
}
