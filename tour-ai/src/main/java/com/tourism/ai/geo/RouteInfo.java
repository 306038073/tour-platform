package com.tourism.ai.geo;

/** 两点路线结果（由高德返回）。source: amap=实时高德 / fallback=高德不可用时的直线估算 */
public record RouteInfo(String mode, int distanceMeters, int durationSeconds, String source, String note) {
    public static RouteInfo fallback(String mode, int meters) {
        // 步行约 1.2 m/s，驾车约 7 m/s；仅作降级兜底
        int sec = "WALKING".equals(mode) ? (int) (meters / 1.2) : (int) (meters / 7.0);
        return new RouteInfo(mode, meters, sec, "fallback", "高德暂不可用，按直线距离估算");
    }
}
