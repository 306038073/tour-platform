package com.tourism.user.wechat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tourism.common.exception.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 真实微信登录实现：调用微信 jscode2session 接口用 code 换 openid。
 * 仅当 tour.wx.mock=false 时启用（把 WX_MOCK 环境变量设为 false，并配好 WX_APP_ID / WX_APP_SECRET）。
 *
 * 注意：AppSecret 只从配置读取，日志里绝不打印；日志只打印 errcode 和 openid 前缀。
 */
@Component
@ConditionalOnProperty(prefix = "tour.wx", name = "mock", havingValue = "false")
public class WxRealCodeToOpenid implements WxCodeToOpenid {

    private static final Logger log = LoggerFactory.getLogger(WxRealCodeToOpenid.class);
    private static final String URL = "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code";

    private final WxConfig wxConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public WxRealCodeToOpenid(WxConfig wxConfig) {
        this.wxConfig = wxConfig;
    }

    @Override
    public String code2openid(String code) {
        if (wxConfig.getAppId() == null || wxConfig.getAppId().isBlank()
                || wxConfig.getAppSecret() == null || wxConfig.getAppSecret().isBlank()) {
            throw new BizException(10010, "微信登录未配置，请联系管理员（缺少 WX_APP_ID / WX_APP_SECRET）");
        }
        try {
            String url = String.format(URL,
                    URLEncoder.encode(wxConfig.getAppId(), StandardCharsets.UTF_8),
                    URLEncoder.encode(wxConfig.getAppSecret(), StandardCharsets.UTF_8),
                    URLEncoder.encode(code, StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200) {
                log.warn("微信 jscode2session HTTP {}", resp.statusCode());
                throw new BizException(10011, "微信登录服务暂时不可用，请稍后再试");
            }
            JsonNode node = objectMapper.readTree(resp.body());
            String openid = node.path("openid").asText("");
            if (openid.isBlank()) {
                int errcode = node.path("errcode").asInt(-1);
                String errmsg = node.path("errmsg").asText("");
                log.warn("微信 jscode2session 失败 errcode={} errmsg={}", errcode, errmsg);
                throw new BizException(10012, "微信登录失败：" + wxErrorMessage(errcode));
            }
            log.info("微信登录成功 openid 前缀={}", openid.length() > 8 ? openid.substring(0, 8) + "***" : "***");
            return openid;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("微信 jscode2session 调用异常: {}", e.getClass().getSimpleName());
            throw new BizException(10011, "微信登录服务暂时不可用，请稍后再试");
        }
    }

    private static String wxErrorMessage(int errcode) {
        return switch (errcode) {
            case 40029 -> "code 无效或已过期，请重新授权";
            case 45011 -> "操作太频繁，请稍后再试";
            case 40226 -> "登录受限，请稍后再试";
            case 40013 -> "AppID 无效";
            case 40125 -> "AppSecret 无效";
            default -> "请稍后再试（" + errcode + "）";
        };
    }
}
