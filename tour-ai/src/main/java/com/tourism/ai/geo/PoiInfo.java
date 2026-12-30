package com.tourism.ai.geo;

/** 高德 POI 结果（名称/地址/坐标/电话/评分）。 */
public record PoiInfo(String name, String address, String lng, String lat, String tel, String type,
                      String distance, String rating, String cost) {
}
