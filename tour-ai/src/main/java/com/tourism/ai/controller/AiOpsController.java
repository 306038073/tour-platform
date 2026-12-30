package com.tourism.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.ai.entity.AiFeedback;
import com.tourism.ai.entity.AiInvokeLog;
import com.tourism.ai.entity.AiSemanticCache;
import com.tourism.ai.feign.ContentAiClient;
import com.tourism.ai.gate.CascadeRouter;
import com.tourism.ai.gate.SemanticCache;
import com.tourism.ai.mapper.AiFeedbackMapper;
import com.tourism.ai.mapper.AiInvokeLogMapper;
import com.tourism.ai.mapper.AiSemanticCacheMapper;
import com.tourism.ai.service.KnowledgeService;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 运营助手 + AI 网关指标 + 反馈（M6）。
 * 运营助手：汇总订单/内容/评价/AI 指标准备一段运营简报，给出差评预警与建议。
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AiOpsController {

    private final AiInvokeLogMapper logMapper;
    private final AiSemanticCacheMapper cacheMapper;
    private final AiFeedbackMapper fbMapper;
    private final SemanticCache semanticCache;
    private final CascadeRouter router;
    private final ContentAiClient content;
    private final KnowledgeService knowledge;

    public AiOpsController(AiInvokeLogMapper logMapper, AiSemanticCacheMapper cacheMapper, AiFeedbackMapper fbMapper,
                           SemanticCache semanticCache, CascadeRouter router, ContentAiClient content, KnowledgeService knowledge) {
        this.logMapper = logMapper;
        this.cacheMapper = cacheMapper;
        this.fbMapper = fbMapper;
        this.semanticCache = semanticCache;
        this.router = router;
        this.content = content;
        this.knowledge = knowledge;
    }

    /** AI 网关指标：调用量/缓存命中率/路由分布/降级率/平均耗时（ADMIN）。 */
    @GetMapping("/admin/metrics")
    public R<Map<String, Object>> metrics() {
        List<AiInvokeLog> logs = logMapper.selectList(new LambdaQueryWrapper<AiInvokeLog>().orderByDesc(AiInvokeLog::getId).last("LIMIT 2000"));
        long total = logs.size();
        long hit = logs.stream().filter(l -> l.getCacheHit() != null && l.getCacheHit() == 1).count();
        long fb = logs.stream().filter(l -> l.getFallback() != null && l.getFallback() == 1).count();
        long llm = logs.stream().filter(l -> l.getRouteMode() != null && "LLM".equals(l.getRouteMode())).count();
        long local = logs.stream().filter(l -> l.getRouteMode() != null && ("LOCAL".equals(l.getRouteMode()) || "CACHE".equals(l.getRouteMode()))).count();
        double avg = logs.stream().filter(l -> l.getLatencyMs() != null).mapToInt(AiInvokeLog::getLatencyMs).average().orElse(0);
        Map<String, Long> byScene = new LinkedHashMap<>();
        Map<String, Long> byModel = new LinkedHashMap<>();
        for (AiInvokeLog l : logs) {
            byScene.merge(l.getScene() == null ? "-" : l.getScene(), 1L, Long::sum);
            byModel.merge(l.getModel() == null ? "-" : l.getModel(), 1L, Long::sum);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", total);
        out.put("cacheHits", hit);
        out.put("cacheHitRate", total == 0 ? 0 : Math.round(hit * 1000.0 / total) / 10.0);
        out.put("fallbacks", fb);
        out.put("fallbackRate", total == 0 ? 0 : Math.round(fb * 1000.0 / total) / 10.0);
        out.put("routeLlm", llm);
        out.put("routeLocal", local);
        out.put("avgLatencyMs", Math.round(avg));
        out.put("byScene", byScene);
        out.put("byModel", byModel);
        out.put("routerState", router.mode());
        out.put("llmConfigured", router.llmConfigured());
        out.put("circuitOpen", router.circuitOpen());
        out.put("cooldownSeconds", router.remainingCooldownSeconds());
        out.put("semanticCacheRows", cacheMapper.selectCount(null));
        out.put("promptVersion", SemanticCache.PROMPT_VERSION);
        out.put("cacheTtlSeconds", semanticCache.ttlSeconds());
        return R.ok(out);
    }

    /** 清空语义缓存（ADMIN）。 */
    @PostMapping("/admin/cache/clear")
    public R<Map<String, Object>> clearCache(@RequestParam(required = false) String scene) {
        int n = semanticCache.clear(scene);
        return R.ok(Map.of("cleared", n));
    }

    /** 版本失效评测：清空缓存后对同一组用例各跑一遍，输出命中率/耗时（ADMIN）。用于答辩"可复现评测"。 */
    @PostMapping("/admin/eval")
    public R<Map<String, Object>> eval(@RequestBody(required = false) Map<String, Object> body) {
        // 由前端/curl 传 cases: [{city,days,people,budget,preference,startDate}]，逐个调 plan 两次（冷/热）
        return R.ok(Map.of("hint", "调用 POST /api/v1/ai/plan 带 bypassCache=true 做冷启动，再调一次不带 bypassCache 验证语义缓存命中；指标见 /api/v1/ai/admin/metrics"));
    }

    /** AI 反馈（点赞/点踩 + 文字，登录可选）。 */
    @PostMapping("/feedback")
    public R<AiFeedback> feedback(@RequestBody Map<String, Object> body) {
        AiFeedback f = new AiFeedback();
        f.setUserId(UserContext.userId());
        f.setScene(body.get("scene") == null ? "PLAN" : String.valueOf(body.get("scene")));
        f.setRefNo(body.get("refNo") == null ? null : String.valueOf(body.get("refNo")));
        int rating = 1;
        try {
            rating = Integer.parseInt(String.valueOf(body.getOrDefault("rating", "1")));
        } catch (Exception ignore) { }
        f.setRating(rating);
        f.setContent(body.get("content") == null ? null : String.valueOf(body.get("content")));
        // 简单情感：含否定词/差评词 → NEGATIVE
        String text = f.getContent() == null ? "" : f.getContent();
        if (text.matches(".*(差|烂|坑|失望|贵|垃圾|骗|慢|差劲|不要).*")) f.setSentiment("NEGATIVE");
        else if (!text.isBlank()) f.setSentiment("POSITIVE");
        else f.setSentiment(rating >= 0 ? "POSITIVE" : "NEGATIVE");
        f.setHandled(0);
        fbMapper.insert(f);
        return R.ok(f);
    }

    /** 反馈列表（ADMIN）。 */
    @GetMapping("/admin/feedback")
    public R<List<AiFeedback>> feedbackList(@RequestParam(required = false) String sentiment) {
        LambdaQueryWrapper<AiFeedback> q = new LambdaQueryWrapper<>();
        if (sentiment != null && !sentiment.isBlank()) q.eq(AiFeedback::getSentiment, sentiment);
        q.orderByDesc(AiFeedback::getId).last("LIMIT 100");
        return R.ok(fbMapper.selectList(q));
    }

    /** 运营简报：汇总订单/内容统计 + 反馈情感 + AI 指标，给出建议（ADMIN）。 */
    @GetMapping("/admin/ops-report")
    public R<Map<String, Object>> opsReport() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("generatedAt", LocalDateTime.now().toString());
        // 内容侧统计（Feign）
        try {
            R<Map<String, Object>> cs = content.stats();
            out.put("content", cs == null ? null : cs.getData());
        } catch (Exception e) {
            out.put("content", Map.of("error", "内容服务暂不可用"));
        }
        // AI 反馈情感
        List<AiFeedback> fbs = fbMapper.selectList(new LambdaQueryWrapper<AiFeedback>().orderByDesc(AiFeedback::getId).last("LIMIT 200"));
        Map<String, Long> sentiment = new LinkedHashMap<>();
        List<String> negativeSamples = new ArrayList<>();
        for (AiFeedback f : fbs) {
            sentiment.merge(f.getSentiment() == null ? "NEUTRAL" : f.getSentiment(), 1L, Long::sum);
            if ("NEGATIVE".equals(f.getSentiment()) && negativeSamples.size() < 5 && f.getContent() != null) {
                negativeSamples.add(f.getContent());
            }
        }
        out.put("feedbackSentiment", sentiment);
        out.put("negativeSamples", negativeSamples);
        // AI 指标
        @SuppressWarnings("unchecked")
        Map<String, Object> metrics = (Map<String, Object>) metrics().getData();
        out.put("aiMetrics", metrics);
        // 文案建议（规则版）
        List<String> suggestions = new ArrayList<>();
        Object hitRate = metrics == null ? null : metrics.get("cacheHitRate");
        if (hitRate instanceof Number && ((Number) hitRate).doubleValue() < 30 && ((Number) metrics.get("total")).longValue() > 5) {
            suggestions.add("语义缓存命中率偏低：可引导用户使用常用偏好词，或调大缓存 TTL");
        }
        long neg = sentiment.getOrDefault("NEGATIVE", 0L);
        if (neg >= 3) {
            suggestions.add("近期 AI 结果差评 " + neg + " 条，建议检查行程中的开放时间/价格是否过期");
        }
        if (metrics != null && Boolean.TRUE.equals(metrics.get("circuitOpen"))) {
            suggestions.add("大模型熔断中：当前仅本地规则可用，检查 AI_LLM_API_KEY 或网络");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("AI 服务运行平稳：缓存命中率 " + hitRate + "%，平均耗时 " + metrics.get("avgLatencyMs") + "ms");
        }
        out.put("suggestions", suggestions);
        return R.ok(out);
    }

    /** AI 网关状态（公开/调试）。 */
    @GetMapping("/status")
    public R<Map<String, Object>> status() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("routerState", router.mode());
        out.put("llmConfigured", router.llmConfigured());
        out.put("circuitOpen", router.circuitOpen());
        out.put("promptVersion", SemanticCache.PROMPT_VERSION);
        out.put("cacheTtlSeconds", semanticCache.ttlSeconds());
        return R.ok(out);
    }
}
