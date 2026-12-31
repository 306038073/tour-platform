package com.tourism.ai.controller;

import com.tourism.ai.entity.AiConversation;
import com.tourism.ai.entity.AiMessage;
import com.tourism.ai.entity.RoutePlan;
import com.tourism.ai.mapper.AiConversationMapper;
import com.tourism.ai.mapper.AiMessageMapper;
import com.tourism.ai.mapper.RoutePlanMapper;
import com.tourism.ai.service.KnowledgeService;
import com.tourism.ai.service.PlanService;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AI 行程规划接口（/api/v1/ai/**，走网关，登录后调用；plan 本身游客也可尽量放行——目前需登录）。
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AiPlanController {

    private final PlanService planService;
    private final AiConversationMapper convMapper;
    private final AiMessageMapper msgMapper;
    private final RoutePlanMapper planMapper;
    private final KnowledgeService knowledge;
    private final ObjectMapper om = new ObjectMapper();

    public AiPlanController(PlanService planService, AiConversationMapper convMapper, AiMessageMapper msgMapper,
                            RoutePlanMapper planMapper, KnowledgeService knowledge) {
        this.planService = planService;
        this.convMapper = convMapper;
        this.msgMapper = msgMapper;
        this.planMapper = planMapper;
        this.knowledge = knowledge;
    }

    /**
     * 生成行程规划。body：{city, days, people, budget, preference[], startDate, transport, travelStyle, routeMode, bypassCache}
     */
    @PostMapping("/plan")
    public R<Map<String, Object>> plan(@RequestBody Map<String, Object> body) {
        Long uid = UserContext.userId();
        String city = str(body.get("city"), "南昌");
        int days = intv(body.get("days"), 1);
        int people = intv(body.get("people"), 1);
        int budget = intv(body.get("budget"), 0);
        List<String> pref = list(body.get("preference"));
        String date = str(body.get("startDate"), "");
        String tr = str(body.get("transport"), "WALKING");
        String style = str(body.get("travelStyle"), "悠闲");
        String routeMode = str(body.get("routeMode"), "AUTO");
        boolean bypass = Boolean.TRUE.equals(body.get("bypassCache")) || "true".equals(String.valueOf(body.get("bypassCache")));
        List<String> mustInclude = list(body.get("mustInclude"));

        Map<String, Object> res = planService.plan(city, days, people, budget, pref, date, tr, style, routeMode, bypass, uid, null, mustInclude);

        // 记录会话与消息（有登录用户才记）
        try {
            if (uid != null && res.get("error") == null) {
                AiConversation conv = new AiConversation();
                conv.setUserId(uid);
                conv.setScene("PLAN");
                conv.setStatus(1);
                conv.setTitle((city + " " + days + "天" + style + "行程"));
                convMapper.insert(conv);
                AiMessage q = new AiMessage();
                q.setConversationId(conv.getId());
                q.setRole("user");
                q.setContent(om.writeValueAsString(body));
                msgMapper.insert(q);
                AiMessage a = new AiMessage();
                a.setConversationId(conv.getId());
                a.setRole("assistant");
                a.setContent(String.valueOf(res.get("summary")));
                a.setPlanJson(om.writeValueAsString(res));
                a.setModel(String.valueOf(cast(res.get("generatedBy")).get("mode")));
                a.setCached(Boolean.TRUE.equals(cast(res.get("generatedBy")).get("cacheHit")) ? 1 : 0);
                msgMapper.insert(a);
                res.put("conversationId", conv.getId());
            }
        } catch (Exception e) {
            // 会话记录失败不影响主流程
        }
        return R.ok(res);
    }

    /** 保存行程（可设为公开→同款路线可复制）。 */
    @PostMapping("/plan/save")
    public R<RoutePlan> save(@RequestBody Map<String, Object> body) {
        Long uid = UserContext.userId();
        if (uid == null) return R.fail(401, "请先登录");
        RoutePlan p = new RoutePlan();
        p.setPlanNo("PLAN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        p.setUserId(uid);
        p.setCity(str(body.get("city"), "南昌"));
        p.setDays(intv(body.get("days"), 1));
        p.setTitle(str(body.get("title"), p.getCity() + "行程"));
        try {
            p.setPlanJson(om.writeValueAsString(body.containsKey("plan") ? body.get("plan") : body));
        } catch (Exception e) {
            return R.fail(400, "行程数据格式错误");
        }
        p.setSummary(str(body.get("summary"), ""));
        p.setIsPublic("1".equals(String.valueOf(body.get("isPublic"))) || Boolean.TRUE.equals(body.get("isPublic")) ? 1 : 0);
        p.setUseCount(0);
        planMapper.insert(p);
        return R.ok(p);
    }

    /** 我的行程列表。 */
    @GetMapping("/plan/my")
    public R<List<RoutePlan>> my() {
        Long uid = UserContext.userId();
        if (uid == null) return R.fail(401, "请先登录");
        return R.ok(planMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RoutePlan>()
                .eq(RoutePlan::getUserId, uid).orderByDesc(RoutePlan::getId)));
    }

    /** 公开行程（同款路线广场）。 */
    @GetMapping("/plan/public")
    public R<List<RoutePlan>> publicPlans(@RequestParam(required = false) String city) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RoutePlan> q = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        q.eq(RoutePlan::getIsPublic, 1);
        if (city != null && !city.isBlank()) q.eq(RoutePlan::getCity, city);
        q.orderByDesc(RoutePlan::getUseCount).orderByDesc(RoutePlan::getId).last("LIMIT 50");
        return R.ok(planMapper.selectList(q));
    }

    /** 行程详情（公开或本人）。 */
    @GetMapping("/plan/{planNo}")
    public R<RoutePlan> detail(@PathVariable String planNo) {
        RoutePlan p = planMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RoutePlan>()
                .eq(RoutePlan::getPlanNo, planNo));
        if (p == null) return R.fail(404, "行程不存在");
        Long uid = UserContext.userId();
        if (p.getIsPublic() != 1 && (uid == null || !uid.equals(p.getUserId()))) return R.fail(403, "无权查看");
        return R.ok(p);
    }

    /** 抄同款路线：use_count +1（公开行程，登录可选）。 */
    @PostMapping("/plan/{planNo}/copy")
    public R<RoutePlan> copy(@PathVariable String planNo) {
        RoutePlan p = planMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RoutePlan>()
                .eq(RoutePlan::getPlanNo, planNo));
        if (p == null || p.getIsPublic() != 1) return R.fail(404, "行程不存在或未公开");
        p.setUseCount((p.getUseCount() == null ? 0 : p.getUseCount()) + 1);
        planMapper.updateById(p);
        return R.ok(p);
    }

    /** 删除我的行程。 */
    @DeleteMapping("/plan/{planNo}")
    public R<Void> del(@PathVariable String planNo) {
        Long uid = UserContext.userId();
        RoutePlan p = planMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RoutePlan>()
                .eq(RoutePlan::getPlanNo, planNo));
        if (p == null) return R.fail(404, "行程不存在");
        if (uid == null || !uid.equals(p.getUserId())) return R.fail(403, "无权删除");
        planMapper.deleteById(p.getId());
        return R.ok();
    }

    /** 我的 AI 会话列表（最近 20 个）。 */
    @GetMapping("/conversations")
    public R<List<AiConversation>> conversations() {
        Long uid = UserContext.userId();
        if (uid == null) return R.fail(401, "请先登录");
        return R.ok(convMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getUserId, uid).orderByDesc(AiConversation::getId).last("LIMIT 20")));
    }

    /** 某个会话的消息（回放）。 */
    @GetMapping("/conversations/{id}/messages")
    public R<List<AiMessage>> messages(@PathVariable Long id) {
        Long uid = UserContext.userId();
        AiConversation c = convMapper.selectById(id);
        if (c == null) return R.fail(404, "会话不存在");
        if (uid == null || !uid.equals(c.getUserId())) return R.fail(403, "无权查看");
        return R.ok(msgMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, id).orderByAsc(AiMessage::getId)));
    }

    /** 知识库查询（公开）。 */
    @GetMapping("/knowledge")
    public R<List<com.tourism.ai.entity.AiKnowledge>> knowledge(@RequestParam(required = false) String category,
                                                                  @RequestParam(required = false) String keyword) {
        return R.ok(knowledge.list(category, keyword));
    }

    /** 某个景点对应的导游讲解词（公开）：有知识库用知识库，没有就用景点历史/看点拼一段。 */
    @GetMapping("/guide/{spotId}")
    public R<Map<String, Object>> guide(@PathVariable Long spotId) {
        Map<String, Object> out = new LinkedHashMap<>();
        com.tourism.ai.entity.AiKnowledge k = knowledge.forSpot(spotId, null);
        out.put("spotId", spotId);
        if (k != null) {
            out.put("title", k.getTitle());
            out.put("script", k.getContent());
            out.put("source", "knowledge");
        } else {
            out.put("title", "景点讲解");
            out.put("script", "");
            out.put("source", "none");
        }
        return R.ok(out);
    }

    /** 知识库管理：列表/新增/删除（ADMIN）。 */
    @GetMapping("/admin/knowledge")
    public R<List<com.tourism.ai.entity.AiKnowledge>> adminKnowledge(@RequestParam(required = false) String category,
                                                                       @RequestParam(required = false) String keyword) {
        return R.ok(knowledge.adminList(category, keyword));
    }

    @PostMapping("/admin/knowledge")
    public R<com.tourism.ai.entity.AiKnowledge> adminSave(@RequestBody com.tourism.ai.entity.AiKnowledge k) {
        if (k.getTitle() == null || k.getTitle().isBlank() || k.getContent() == null || k.getContent().isBlank()) {
            return R.fail(400, "title 与 content 不能为空");
        }
        if (k.getCategory() == null || k.getCategory().isBlank()) k.setCategory("SPOT");
        if (k.getEnabled() == null) k.setEnabled(1);
        if (k.getSource() == null) k.setSource("manual");
        return R.ok(knowledge.save(k));
    }

    @DeleteMapping("/admin/knowledge/{id}")
    public R<Void> adminDelete(@PathVariable Long id) {
        knowledge.delete(id);
        return R.ok();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : new LinkedHashMap<>();
    }
    private static String str(Object o, String def) {
        return o == null || String.valueOf(o).isBlank() ? def : String.valueOf(o).trim();
    }
    private static int intv(Object o, int def) {
        try { return Integer.parseInt(String.valueOf(o).trim()); } catch (Exception e) { return def; }
    }
    @SuppressWarnings("unchecked")
    private static List<String> list(Object o) {
        if (o instanceof List) return ((List<Object>) o).stream().map(String::valueOf).collect(java.util.stream.Collectors.toList());
        if (o instanceof String && !((String) o).isBlank()) return List.of(((String) o).split(","));
        return List.of();
    }
}
