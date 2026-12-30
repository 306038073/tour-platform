package com.tourism.ai.geo;

/** 某一天天气（高德天气预报）。 */
public record WeatherDay(String date, String dayWeather, String nightWeather, String dayTemp, String nightTemp,
                         String dayWind, String source) {
}
