package com.tourism.marketing.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.marketing.dto.JoinRequest;
import com.tourism.marketing.entity.ActivityBanner;
import com.tourism.marketing.entity.Groupbuy;
import com.tourism.marketing.entity.GroupbuyTeam;
import com.tourism.marketing.entity.Promotion;
import com.tourism.marketing.entity.Seckill;
import com.tourism.marketing.service.BannerService;
import com.tourism.marketing.service.GroupbuyService;
import com.tourism.marketing.service.PromotionService;
import com.tourism.marketing.service.SeckillService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 营销用户端接口（/api/v1/marketing/**）。公开只读：促销/秒杀/拼团/活动位列表；抢购/参团需登录。 */
@RestController
@RequestMapping("/api/v1/marketing")
public class MarketingController {

    private final PromotionService promotionService;
    private final SeckillService seckillService;
    private final GroupbuyService groupbuyService;
    private final BannerService bannerService;

    public MarketingController(PromotionService promotionService, SeckillService seckillService,
                               GroupbuyService groupbuyService, BannerService bannerService) {
        this.promotionService = promotionService;
        this.seckillService = seckillService;
        this.groupbuyService = groupbuyService;
        this.bannerService = bannerService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    // ---------- 公开只读 ----------
    @GetMapping("/promotion")
    public R<List<Promotion>> promotions() {
        return R.ok(promotionService.publicList());
    }

    @GetMapping("/seckill")
    public R<List<Seckill>> seckills() {
        return R.ok(seckillService.publicList());
    }

    @GetMapping("/groupbuy")
    public R<List<Groupbuy>> groupbuys() {
        return R.ok(groupbuyService.publicList());
    }

    @GetMapping("/groupbuy/{id}/teams")
    public R<List<GroupbuyTeam>> teams(@PathVariable Long id) {
        return R.ok(groupbuyService.activeTeams(id));
    }

    @GetMapping("/team/{teamId}")
    public R<GroupbuyTeam> teamDetail(@PathVariable Long teamId) {
        return R.ok(groupbuyService.teamDetail(teamId));
    }

    @GetMapping("/banner")
    public R<List<ActivityBanner>> banners(@RequestParam(required = false, defaultValue = "HOME") String position) {
        return R.ok(bannerService.publicList(position));
    }

    // ---------- 需登录 ----------
    /** 秒杀抢购：{useDate, slot?, contactName?, contactPhone?} */
    @PostMapping("/seckill/{id}/grab")
    public R<Map<String, Object>> grab(@PathVariable Long id, @Valid @RequestBody JoinRequest req) {
        return R.ok(seckillService.grab(uid(), id, req));
    }

    @GetMapping("/seckill/{id}/my")
    public R<Map<String, Object>> myGrab(@PathVariable Long id) {
        return R.ok(seckillService.myResult(uid(), id));
    }

    /** 拼团：带 teamId 为参团，否则开新团 */
    @PostMapping("/groupbuy/{id}/join")
    public R<Map<String, Object>> joinGroupbuy(@PathVariable Long id, @Valid @RequestBody JoinRequest req) {
        return R.ok(groupbuyService.join(uid(), id, req));
    }

    @GetMapping("/groupbuy/my-teams")
    public R<List<GroupbuyTeam>> myTeams() {
        return R.ok(groupbuyService.myTeams(uid()));
    }
}
