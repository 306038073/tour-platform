package com.tourism.marketing.controller;

import com.tourism.common.result.R;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康探针接口：M0 阶段用来验证服务能启动、能被访问。
 */
@RestController
@RequestMapping("/api/v1/marketing")
public class HealthController {

    @Value("${spring.application.name}")
    private String appName;

    @GetMapping("/ping")
    public R<String> ping() {
        return R.ok(appName + " 服务运行中");
    }
}
