package com.tourism.user.wechat;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信小程序配置（环境变量注入，绝不写进仓库）。
 *   WX_APP_ID / WX_APP_SECRET：小程序 AppID 与 AppSecret
 *   WX_MOCK=true（默认）：不调微信，用 code 直接造一个稳定的 openid（本地/答辩演示用）
 */
@Data
@Component
@ConfigurationProperties(prefix = "tour.wx")
public class WxConfig {
    /** 小程序 AppID */
    private String appId = "";
    /** 小程序 AppSecret */
    private String appSecret = "";
    /** 模拟模式：true 时不发起外部请求，方便没有 AppID / 断网时开发测试 */
    private boolean mock = true;
}
