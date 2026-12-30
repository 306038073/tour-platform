package com.tourism.user.wechat;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 模拟实现：把 code 做 sha256 前 24 位当 openid，同一 code 得到同一 openid（可重复测试）。
 * 只在 tour.wx.mock=true（默认）时生效。
 */
@Component
@ConditionalOnProperty(prefix = "tour.wx", name = "mock", havingValue = "true", matchIfMissing = true)
public class WxMockCodeToOpenid implements WxCodeToOpenid {

    @Override
    public String code2openid(String code) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("mock:" + code).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("mock_");
            for (int i = 0; i < 12; i++) {
                sb.append(String.format("%02x", d[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("mock openid 生成失败", e);
        }
    }
}
