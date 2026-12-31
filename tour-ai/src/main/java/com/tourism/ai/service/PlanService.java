package com.tourism.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tourism.ai.feign.ContentAiClient;
import com.tourism.ai.feign.ResourceAiClient;
import com.tourism.ai.gate.CascadeRouter;
import com.tourism.ai.gate.SemanticCache;
import com.tourism.ai.geo.GeoProvider;
import com.tourism.ai.geo.GeoPoint;
import com.tourism.ai.geo.RouteInfo;
import com.tourism.ai.geo.WeatherDay;
import com.tourism.common.result.R;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 行程规划器（M6 核心）：所有"现实数值"来自高德/本地库，AI 只负责组织与措辞。
 * 链路：语义缓存 → 取数（resource：景点/票/活动；geo：坐标/路线/天气）→ 生成行程 → 质检 → 写缓存/指标。
 */
@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);
    private static final String SCENE = "PLAN";
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SemanticCache cache;
    private final CascadeRouter router;
    private final GeoProvider geo;
    private final ResourceAiClient resource;
    private final ContentAiClient content;
    private final KnowledgeService knowledge;
    private final com.tourism.ai.mapper.AiInvokeLogMapper invokeLogMapper;
    private final ObjectMapper om = new ObjectMapper();

    @Value("${ai.internal-token:tour-internal-dev-2026}")
    private String internalToken;

    public PlanService(SemanticCache cache, CascadeRouter router, GeoProvider geo, ResourceAiClient resource,
                       ContentAiClient content, KnowledgeService knowledge,
                       com.tourism.ai.mapper.AiInvokeLogMapper invokeLogMapper) {
        this.cache = cache;
        this.router = router;
        this.geo = geo;
        this.resource = resource;
        this.content = content;
        this.knowledge = knowledge;
        this.invokeLogMapper = invokeLogMapper;
    }

    /** 请求参数：city 城市、days 天数、people 人数、budget 人均预算(元)、preference 偏好标签、startDate 出发日、transport 交通、travelStyle 节奏、routeMode 路由偏好 */
    public Map<String, Object> plan(String city, int days, int people, int budget, List<String> preference,
                                    String startDate, String transport, String travelStyle,
                                    String routeMode, boolean bypassCache, Long userId, String conversationTitle) {
        return plan(city, days, people, budget, preference, startDate, transport, travelStyle, routeMode, bypassCache, userId, conversationTitle, null);
    }

    /** 带「必须包含」指定景点名（用户换地点/自己挑点）的重载。 */
    public Map<String, Object> plan(String city, int days, int people, int budget, List<String> preference,
                                    String startDate, String transport, String travelStyle,
                                    String routeMode, boolean bypassCache, Long userId, String conversationTitle,
                                    List<String> mustInclude) {
        if (mustInclude != null && !mustInclude.isEmpty()) bypassCache = true; // 指定了地点就不能吃旧缓存
        String cacheSalt = (mustInclude == null || mustInclude.isEmpty()) ? "" : "|must:" + String.join(",", mustInclude);
        long t0 = System.currentTimeMillis();
        String c = (city == null || city.isBlank()) ? "南昌" : city.trim();
        int d = Math.min(Math.max(days, 1), 5);
        int p = Math.max(people, 1);
        String date = (startDate == null || startDate.isBlank()) ? LocalDate.now().plusDays(1).toString() : startDate.trim();
        String style = (travelStyle == null || travelStyle.isBlank()) ? "悠闲" : travelStyle;
        String tr = (transport == null || transport.isBlank()) ? "WALKING" : transport.toUpperCase();
        List<String> prefs = preference == null ? List.of() : preference.stream().map(String::trim).filter(s -> !s.isEmpty()).sorted().collect(Collectors.toList());

        String intent = String.join("|", c, "day" + d, "p" + p, "b" + budget, String.join(",", prefs), date, tr, style) + cacheSalt;

        // 1) 语义缓存
        if (!bypassCache) {
            String hit = cache.get(SCENE, intent);
            if (hit != null) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> m = om.readValue(hit, Map.class);
                    m.put("cacheHit", true);
                    m.put("cached", true);
                    Map<String, Object> gen = cast(m.get("generatedBy"));
                    if (gen != null) {
                        gen.put("cachedAnswer", true);
                    }
                    writeLog(SCENE, "CACHE", "cache", cache.hash(SCENE, intent), true, false, System.currentTimeMillis() - t0, true, null);
                    return m;
                } catch (Exception e) {
                    log.warn("语义缓存内容解析失败: {}", e.getMessage());
                }
            }
        }

        // 2) 取资源数据（本地库，不消耗外部配额）
        List<Map<String, Object>> spots = fetchSpots(c);
        List<Map<String, Object>> events = fetchEvents(date, d);
        List<Map<String, Object>> tickets = fetchTickets(c);
        WeatherDay[] weather = fetchWeather(c, d, date);

        // 3) 选点：按偏好/评分/时长，结合可用时间（每天 2~4 个点）
        List<Map<String, Object>> chosen = pickSpots(spots, prefs, d, style, mustInclude);
        if (chosen.isEmpty()) {
            return errorPlan("该城市暂无可规划景点（请先在管理端录入景区/景点）", c, d, date);
        }

        // 4) 逐天生成行程：每天 2~3 个点 + 真实路线（高德）+ 天气 + 活动提示
        List<Map<String, Object>> dayList = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        int idx = 0;
        int fallbackSegments = 0, amapSegments = 0;
        double totalTicket = 0;
        for (int day = 0; day < d; day++) {
            String dayDate = LocalDate.parse(date).plusDays(day).toString();
            int perDay = "紧凑".equals(style) ? 3 : ("深度游".equals(style) ? 2 : 3);
            List<Map<String, Object>> items = new ArrayList<>();
            Map<String, Object> prev = null;
            String clock = "09:00";
            for (int k = 0; k < perDay && idx < chosen.size(); k++) {
                Map<String, Object> s = chosen.get(idx++);
                double lng = dbl(s.get("lng")), lat = dbl(s.get("lat"));
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("spotId", s.get("id"));
                item.put("name", s.get("name"));
                item.put("address", s.get("address"));
                item.put("lng", lng);
                item.put("lat", lat);
                item.put("arriveTime", clock);
                int dur = intVal(s.get("durationMin"), 90);
                item.put("durationMin", dur);
                item.put("highlights", s.get("highlights"));
                item.put("history", s.get("history"));
                item.put("costRef", s.get("costRef"));
                item.put("openTime", s.get("openTime"));
                item.put("rating", s.get("rating"));
                // 路线：前一个点 → 本点（高德真实步行/驾车）
                if (prev != null) {
                    RouteInfo r = geo.route(tr, dbl(prev.get("lng")), dbl(prev.get("lat")), lng, lat);
                    Map<String, Object> seg = new LinkedHashMap<>();
                    seg.put("from", prev.get("name"));
                    seg.put("to", s.get("name"));
                    seg.put("mode", r.mode());
                    seg.put("distanceMeters", r.distanceMeters());
                    seg.put("durationMinutes", Math.max(1, r.durationSeconds() / 60));
                    seg.put("source", r.source());
                    if (r.note() != null && !r.note().isBlank()) {
                        seg.put("note", r.note());
                    }
                    item.put("routeFromPrev", seg);
                    if ("amap".equals(r.source())) amapSegments++; else fallbackSegments++;
                    clock = addMinutes(clock, Math.max(1, r.durationSeconds() / 60));
                }
                item.put("leaveTime", addMinutes(clock, dur));
                clock = addMinutes(clock, dur + 20);
                items.add(item);
                prev = s;
            }
            // 当天活动（真实库 data）
            List<Map<String, Object>> dayEvents = events.stream()
                    .filter(e -> String.valueOf(e.get("startTime")).startsWith(dayDate))
                    .collect(Collectors.toList());
            Map<String, Object> dayMap = new LinkedHashMap<>();
            dayMap.put("day", day + 1);
            dayMap.put("date", dayDate);
            WeatherDay w = day < weather.length ? weather[day] : (weather.length > 0 ? weather[weather.length - 1] : null);
            if (w != null) {
                Map<String, Object> wm = new LinkedHashMap<>();
                wm.put("dayWeather", w.dayWeather());
                wm.put("nightWeather", w.nightWeather());
                wm.put("dayTemp", w.dayTemp());
                wm.put("nightTemp", w.nightTemp());
                wm.put("wind", w.dayWind());
                wm.put("source", w.source());
                dayMap.put("weather", wm);
            } else {
                dayMap.put("weather", null);
                warnings.add(dayDate + " 无天气预报（高德实时不可用或超出预报天数）");
            }
            dayMap.put("events", dayEvents);
            dayMap.put("spots", items);
            dayList.add(dayMap);
        }

        // 5) 票务与预算
        // 门票预算：按"去的景区"去重，每个景区取其最便宜票种算一张（同一景区多个景点不重复买票）
        java.util.Set<Long> visitedScenic = new java.util.LinkedHashSet<>();
        for (Map<String, Object> s : chosen) {
            Long sid = lngVal(s.get("scenicId"));
            if (sid != null) visitedScenic.add(sid);
        }
        for (Long sid : visitedScenic) {
            Double minPrice = null;
            for (Map<String, Object> t : tickets) {
                Long ts = lngVal(t.get("scenicId"));
                if (sid.equals(ts)) {
                    double price = dbl(t.get("price"));
                    if (minPrice == null || price < minPrice) minPrice = price;
                }
            }
            if (minPrice != null) totalTicket += minPrice;
        }
        List<Map<String, Object>> ticketList = tickets.stream().limit(5).collect(Collectors.toList());
        Map<String, Object> budgetInfo = new LinkedHashMap<>();
        budgetInfo.put("people", p);
        budgetInfo.put("budgetPerPerson", budget);
        budgetInfo.put("ticketPerPerson", round2(totalTicket));
        budgetInfo.put("ticketTotal", round2(totalTicket * p));
        if (budget > 0) {
            budgetInfo.put("withinBudget", totalTicket <= budget);
            budgetInfo.put("suggestion", totalTicket <= budget ? "门票在预算内，剩余可留给餐饮/交通" : "门票已超预算，可减少付费景点或改选免费景点");
        }

        // 6) 生成文字（AI 只措辞）：本地规则 or 大模型（级联路由）
        String routeDecided = router.decide(routeMode);
        String model = "local-rules";
        boolean fallback = false;
        String summary;
        if ("LLM".equals(routeDecided)) {
            try {
                summary = llmSummary(c, d, style, prefs, dayList, tickets);
                model = "llm:" + llmModelName();
            } catch (Exception e) {
                router.onLlmFailure(e.getMessage() == null ? "unknown" : e.getMessage());
                fallback = true;
                summary = localSummary(c, d, style, prefs, dayList, totalTicket, budget, p);
            }
        } else {
            summary = localSummary(c, d, style, prefs, dayList, totalTicket, budget, p);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", c);
        result.put("days", d);
        result.put("people", p);
        result.put("startDate", date);
        result.put("travelStyle", style);
        result.put("preference", prefs);
        result.put("transport", tr);
        result.put("summary", summary);
        result.put("highlights", chosen.stream().map(s -> s.get("name")).collect(Collectors.toList()));
        result.put("dayPlans", dayList);
        result.put("budget", budgetInfo);
        result.put("tickets", ticketList);
        result.put("warnings", warnings);
        Map<String, Object> gen = new LinkedHashMap<>();
        gen.put("mode", model);
        gen.put("routeDecision", routeDecided);
        gen.put("routerState", router.mode());
        gen.put("llmConfigured", router.llmConfigured());
        gen.put("fallback", fallback);
        gen.put("amapSegments", amapSegments);
        gen.put("fallbackSegments", fallbackSegments);
        gen.put("routeSource", amapSegments > 0 ? "amap" : (fallbackSegments > 0 ? "fallback" : "none"));
        gen.put("weatherSource", weather.length > 0 ? weather[0].source() : "none");
        gen.put("cached", false);
        gen.put("cacheHit", false);
        gen.put("realDataNotice", "坐标/路线/天气来自高德开放平台（或降级估算），票价/活动来自本地库，标注于各字段 source");
        result.put("generatedBy", gen);
        result.put("cacheKey", cache.hash(SCENE, intent));

        // 7) 写缓存 + 指标
        try {
            cache.put(SCENE, intent, om.writeValueAsString(result));
        } catch (Exception e) {
            log.warn("写语义缓存失败: {}", e.getMessage());
        }
        writeLog(SCENE, routeDecided, model, cache.hash(SCENE, intent), false, fallback, System.currentTimeMillis() - t0, true, null);
        return result;
    }

    // ---------------- data fetch ----------------
    private List<Map<String, Object>> fetchSpots(String city) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            R<List<Map<String, Object>>> scenicResp = resource.scenicList(city);
            List<Map<String, Object>> scenics = scenicResp == null || scenicResp.getData() == null ? List.of() : scenicResp.getData();
            if (scenics.isEmpty()) {
                // 城市名没匹配到（如"南昌市"）→ 直接取全部景区再按名称模糊匹配
                R<List<Map<String, Object>>> all = resource.scenicList(null);
                scenics = all == null || all.getData() == null ? List.of() : all.getData().stream()
                        .filter(m -> String.valueOf(m.get("city")).contains(city.replace("市", "")) || city.replace("市", "").contains(String.valueOf(m.get("city"))))
                        .collect(Collectors.toList());
            }
            for (Map<String, Object> sc : scenics) {
                Long sid = lngVal(sc.get("id"));
                R<List<Map<String, Object>>> spotsResp = resource.spotList(sid);
                if (spotsResp != null && spotsResp.getData() != null) {
                    for (Map<String, Object> sp : spotsResp.getData()) {
                        sp.put("scenicId", sid);
                        sp.put("scenicName", sc.get("name"));
                        out.add(sp);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("取景点失败: {}", e.getMessage());
        }
        return out;
    }

    private List<Map<String, Object>> fetchEvents(String startDate, int days) {
        try {
            String to = LocalDate.parse(startDate).plusDays(days).toString();
            R<List<Map<String, Object>>> r = resource.eventList(startDate, to);
            return r == null || r.getData() == null ? List.of() : r.getData();
        } catch (Exception e) {
            log.warn("取活动失败: {}", e.getMessage());
            return List.of();
        }
    }

    private List<Map<String, Object>> fetchTickets(String city) {
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            R<List<Map<String, Object>>> scenics = resource.scenicList(city);
            List<Map<String, Object>> list = scenics == null || scenics.getData() == null ? List.of() : scenics.getData();
            for (Map<String, Object> sc : list) {
                Long sid = lngVal(sc.get("id"));
                R<List<Map<String, Object>>> tr = resource.ticketList(sid);
                if (tr != null && tr.getData() != null) {
                    for (Map<String, Object> t : tr.getData()) {
                        t.put("scenicName", sc.get("name"));
                        out.add(t);
                    }
                }
            }
            return out;
        } catch (Exception e) {
            log.warn("取票种失败: {}", e.getMessage());
            return List.of();
        }
    }

    private WeatherDay[] fetchWeather(String city, int days, String startDate) {
        String code = cityCode(city);
        if (code == null) {
            return new WeatherDay[0];
        }
        try {
            List<WeatherDay> all = geo.forecast(code);
            // 只保留行程日期范围内的
            return all.stream().filter(w -> w.date().compareTo(startDate) >= 0
                    && w.date().compareTo(LocalDate.parse(startDate).plusDays(days - 1L).toString()) <= 0).toArray(WeatherDay[]::new);
        } catch (Exception e) {
            log.warn("取天气失败: {}", e.getMessage());
            return new WeatherDay[0];
        }
    }

    private static String cityCode(String city) {
        String c = city == null ? "" : city.replace("市", "");
        if (c.contains("南昌")) return "360100";
        if (c.contains("北京")) return "110000";
        if (c.contains("上海")) return "310000";
        if (c.contains("广州")) return "440100";
        if (c.contains("深圳")) return "440300";
        if (c.contains("杭州")) return "330100";
        if (c.contains("九江")) return "360400";
        if (c.contains("景德镇")) return "360200";
        return null;
    }

    // ---------------- selection ----------------
    private List<Map<String, Object>> pickSpots(List<Map<String, Object>> spots, List<String> prefs, int days, String style, List<String> mustInclude) {
        if (spots == null || spots.isEmpty()) {
            return List.of();
        }
        int need = Math.min(spots.size(), Math.max(days * 3, 3));
        // 按偏好关键词匹配打分 + 评分加权
        List<Map<String, Object>> pool = new ArrayList<>(spots);
        pool.sort(Comparator.comparingDouble((Map<String, Object> s) -> score(s, prefs)).reversed());
        List<Map<String, Object>> chosen = new ArrayList<>(pool.subList(0, need));
        // 用户指定要去的点：即便打分不高也优先放进行程（替换掉得分最低的一个）
        if (mustInclude != null && !mustInclude.isEmpty()) {
            for (String name : mustInclude) {
                boolean already = chosen.stream().anyMatch(m -> String.valueOf(m.get("name")).contains(name));
                if (!already) {
                    for (Map<String, Object> m : spots) {
                        if (String.valueOf(m.get("name")).contains(name)) {
                            if (!chosen.isEmpty()) chosen.remove(chosen.size() - 1);
                            chosen.add(m);
                            break;
                        }
                    }
                }
            }
        }
        // 排个合理顺序：大致按经度从西到东（减少来回折返；真正的路线见高德）
        chosen.sort(Comparator.comparingDouble(s -> dbl(s.get("lng"))));
        return chosen;
    }

    private static double score(Map<String, Object> s, List<String> prefs) {
        double sc = dbl(s.get("rating")) * 10;
        String text = (String.valueOf(s.get("name")) + String.valueOf(s.get("highlights")) + String.valueOf(s.get("history"))).toLowerCase();
        for (String p : prefs) {
            if (text.contains(p.toLowerCase())) sc += 15;
        }
        // 偏好词与景点类别的近似词
        if (prefs.contains("历史") && (text.contains("旧址") || text.contains("千年") || text.contains("博物") || text.contains("古"))) sc += 12;
        if (prefs.contains("亲子") && (text.contains("水上") || text.contains("乐园") || text.contains("摩天轮") || text.contains("动物园"))) sc += 12;
        if (prefs.contains("夜游") && (text.contains("夜景") || text.contains("灯光") || text.contains("喷泉") || text.contains("江景"))) sc += 12;
        if (prefs.contains("美食") && (text.contains("美食") || text.contains("小吃") || text.contains("塔下"))) sc += 10;
        return sc;
    }

    // ---------------- wording ----------------
    private String localSummary(String city, int d, String style, List<String> prefs, List<Map<String, Object>> dayList,
                                double ticket, int budget, int people) {
        StringBuilder sb = new StringBuilder();
        sb.append(city).append(" ").append(d).append(" 天").append(style).append("行程：");
        List<String> names = new ArrayList<>();
        for (Map<String, Object> day : dayList) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) day.get("spots");
            List<String> dayNames = items.stream().map(m -> String.valueOf(m.get("name"))).collect(Collectors.toList());
            names.add("第" + day.get("day") + "天 " + String.join(" → ", dayNames));
        }
        sb.append(String.join("；", names)).append("。");
        if (!prefs.isEmpty()) {
            sb.append("按你偏好的「").append(String.join("/", prefs)).append("」优先安排。");
        }
        sb.append("人均门票约").append((int) Math.round(ticket)).append("元");
        if (budget > 0) {
            sb.append("，").append(ticket <= budget ? "在预算内" : "已超预算，可少选付费景点");
        }
        sb.append("。");
        sb.append("路线距离和用时来自高德实时计算，天气为高德预报，出发前请再确认开放时间与活动安排。");
        return sb.toString();
    }

    private String llmSummary(String city, int d, String style, List<String> prefs, List<Map<String, Object>> dayList, List<Map<String, Object>> tickets) {
        String key = "tourism.llm-summary";
        try {
            String base = baseUrl();
            String body = om.writeValueAsString(Map.of(
                    "model", llmModelName(),
                    "messages", List.of(
                            Map.of("role", "system", "content", "你是南昌本地旅游向导。只根据我给的景点列表做一句轻松自然的行程总结（120字内，不要编造未给出的景点信息）。"),
                            Map.of("role", "user", "content", "城市：" + city + "，天数：" + d + "，节奏：" + style + "，偏好：" + String.join(",", prefs) + "。行程：" + dayList.toString())),
                    "max_tokens", 220,
                    "temperature", 0.7));
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/chat/completions"))
                    .timeout(java.time.Duration.ofMillis(15000))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + llmKey())
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body))
                    .build();
            java.net.http.HttpResponse<String> resp = java.net.http.HttpClient.newHttpClient().send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                throw new RuntimeException("LLM HTTP " + resp.statusCode());
            }
            com.fasterxml.jackson.databind.JsonNode node = om.readTree(resp.body());
            String text = node.path("choices").path(0).path("message").path("content").asText("");
            if (text.isBlank()) {
                throw new RuntimeException("LLM 返回为空");
            }
            router.onLlmSuccess();
            return text.trim();
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage() == null ? "LLM 调用失败" : e.getMessage());
        }
    }

    @Value("${ai.llm-base-url:https://api.deepseek.com}")
    private String llmBaseUrl;
    @Value("${ai.llm-api-key:}")
    private String llmApiKey;
    @Value("${ai.llm-model:deepseek-chat}")
    private String llmModel;

    private String baseUrl() {
        String b = llmBaseUrl == null ? "" : llmBaseUrl.trim();
        return b.endsWith("/") ? b.substring(0, b.length() - 1) : b;
    }

    private String llmKey() {
        return llmApiKey == null ? "" : llmApiKey.trim();
    }

    private String llmModelName() {
        return llmModel == null || llmModel.isBlank() ? "deepseek-chat" : llmModel.trim();
    }

    private Map<String, Object> errorPlan(String msg, String city, int d, String date) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("city", city);
        m.put("days", d);
        m.put("startDate", date);
        m.put("error", msg);
        m.put("summary", msg);
        m.put("dayPlans", List.of());
        m.put("warnings", List.of(msg));
        return m;
    }

    // ---------------- utils ----------------
    private void writeLog(String scene, String routeMode, String model, String key, boolean cacheHit, boolean fallback, long latencyMs, boolean success, String err) {
        try {
            com.tourism.ai.entity.AiInvokeLog l = new com.tourism.ai.entity.AiInvokeLog();
            l.setScene(scene);
            l.setRouteMode(routeMode == null ? "AUTO" : routeMode);
            l.setModel(model);
            l.setPromptKey(key);
            l.setCacheHit(cacheHit ? 1 : 0);
            l.setFallback(fallback ? 1 : 0);
            l.setLatencyMs((int) Math.min(Integer.MAX_VALUE, latencyMs));
            l.setSuccess(success ? 1 : 0);
            l.setErrorMsg(err == null ? null : err.substring(0, Math.min(err.length(), 250)));
            invokeLogMapper.insert(l);
        } catch (Exception e) {
            log.warn("写 AI 指标失败: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : null;
    }

    private static double dbl(Object o) {
        if (o == null) return 0;
        try {
            return Double.parseDouble(String.valueOf(o));
        } catch (Exception e) {
            return 0;
        }
    }

    private static int intVal(Object o, int def) {
        if (o == null) return def;
        try {
            String s = String.valueOf(o);
            if (s.contains(".")) return (int) Double.parseDouble(s);
            return Integer.parseInt(s);
        } catch (Exception e) {
            return def;
        }
    }

    private static Long lngVal(Object o) {
        try {
            return Long.parseLong(String.valueOf(o).split("\\.")[0]);
        } catch (Exception e) {
            return null;
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static String addMinutes(String hhmm, int add) {
        try {
            String[] p = hhmm.split(":");
            int total = Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]) + add;
            return String.format("%02d:%02d", (total / 60) % 24, total % 60);
        } catch (Exception e) {
            return hhmm;
        }
    }
}
