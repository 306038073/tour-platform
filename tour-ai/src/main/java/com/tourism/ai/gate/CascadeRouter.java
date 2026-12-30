package com.tourism.ai.gate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI 网关三件套之二：级联路由（先本地规则，本地不行再外部大模型；外部连续失败则熔断回退本地）。
 * - routeMode=AUTO：默认本地规则（不花钱、不依赖网络、稳定）；配置了 AI_LLM_MODE=llm + AI_LLM_API_KEY 时优先大模型；
 * - 外部调用连续失败 N 次 → 冷却期内直接走本地规则（sentinel 熔断的轻量版，可演示"降级"）；
 * - FAST 固定本地规则；DEEP 固定大模型（需已配置）。
 */
@Component
public class CascadeRouter {

    private static final Logger log = LoggerFactory.getLogger(CascadeRouter.class);

    @Value("${ai.llm-mode:local}")
    private String llmMode;

    @Value("${ai.llm-api-key:}")
    private String llmApiKey;

    @Value("${ai.llm-fail-threshold:3}")
    private int failThreshold;

    @Value("${ai.llm-cooldown-seconds:60}")
    private int cooldownSeconds;

    private final AtomicInteger consecutiveFail = new AtomicInteger(0);
    private volatile long circuitOpenUntil = 0;

    /** DEEP/llm 是否已配置可用（有 key）。 */
    public boolean llmConfigured() {
        return llmApiKey != null && !llmApiKey.isBlank();
    }

    /** 当前是否熔断中（外部失败过多，冷却期内）。 */
    public boolean circuitOpen() {
        return System.currentTimeMillis() < circuitOpenUntil;
    }

    /**
     * 选路：返回 "LLM" 或 "LOCAL"。
     *
     * @param requested AUTO / FAST / DEEP（用户或接口显式要求，可空= AUTO）
     */
    public String decide(String requested) {
        String r = requested == null ? "AUTO" : requested.toUpperCase();
        if ("FAST".equals(r)) {
            return "LOCAL";
        }
        if ("DEEP".equals(r)) {
            return (llmConfigured() && !circuitOpen()) ? "LLM" : "LOCAL";
        }
        // AUTO
        if (!"llm".equalsIgnoreCase(llmMode) || !llmConfigured()) {
            return "LOCAL";
        }
        return circuitOpen() ? "LOCAL" : "LLM";
    }

    /** 外部调用成功后调用：清零失败计数。 */
    public void onLlmSuccess() {
        consecutiveFail.set(0);
    }

    /** 外部调用失败后调用：连续失败超过阈值则打开熔断器 cooldown 秒。 */
    public void onLlmFailure(String reason) {
        int n = consecutiveFail.incrementAndGet();
        log.warn("LLM 调用失败（连续 {} 次）: {}", n, reason);
        if (n >= failThreshold) {
            circuitOpenUntil = System.currentTimeMillis() + cooldownSeconds * 1000L;
            consecutiveFail.set(0);
            log.warn("LLM 熔断打开 {} 秒，期间自动回退本地规则", cooldownSeconds);
        }
    }

    public String mode() {
        return llmMode + (llmConfigured() ? "" : "(no-key)") + (circuitOpen() ? "(circuit-open)" : "");
    }

    public int remainingCooldownSeconds() {
        long left = circuitOpenUntil - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) Math.ceil(left / 1000.0);
    }
}
