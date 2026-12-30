package com.tourism.ai.geo;

import java.util.List;

/**
 * 地理外部数据的适配层（ADR-006：接口抽象 + 可替换实现 + 降级）。
 * 业务代码只依赖本接口；当前实现是 AmapGeoProvider（高德 Web 服务），以后换百度/腾讯只换实现类。
 */
public interface GeoProvider {

    /** 地址 → 坐标（高德地理编码）；失败返回 null。 */
    GeoPoint geocode(String address, String city);

    /** 步行/驾车路线（高德方向 API）；失败返回 fallback 结果（source=fallback）。 */
    RouteInfo route(String mode, double fromLng, double fromLat, double toLng, double toLat);

    /** 城市多日天气预报（高德预报 API）；失败返回空列表。 */
    List<WeatherDay> forecast(String cityCode);

    /** 周边/关键字 POI 搜索；失败返回空列表。 */
    List<PoiInfo> searchPoi(String keyword, String city, double lng, double lat, int radius, int limit);
}
