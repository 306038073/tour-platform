package com.tourism.marketing.controller;

import com.tourism.common.result.R;
import com.tourism.marketing.dto.BannerSaveRequest;
import com.tourism.marketing.dto.GroupbuySaveRequest;
import com.tourism.marketing.dto.PromotionSaveRequest;
import com.tourism.marketing.dto.SeckillSaveRequest;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 营销管理端接口（/api/v1/marketing/admin/**，ADMIN）。 */
@RestController
@RequestMapping("/api/v1/marketing/admin")
public class AdminMarketingController {

    private final PromotionService promotionService;
    private final SeckillService seckillService;
    private final GroupbuyService groupbuyService;
    private final BannerService bannerService;

    public AdminMarketingController(PromotionService promotionService, SeckillService seckillService,
                                    GroupbuyService groupbuyService, BannerService bannerService) {
        this.promotionService = promotionService;
        this.seckillService = seckillService;
        this.groupbuyService = groupbuyService;
        this.bannerService = bannerService;
    }

    // 促销
    @GetMapping("/promotion/list")
    public R<List<Promotion>> promotions() {
        return R.ok(promotionService.adminList());
    }

    @PostMapping("/promotion/save")
    public R<Promotion> savePromotion(@Valid @RequestBody PromotionSaveRequest req) {
        return R.ok(promotionService.save(req));
    }

    @PostMapping("/promotion/delete/{id}")
    public R<Void> deletePromotion(@PathVariable Long id) {
        promotionService.delete(id);
        return R.ok();
    }

    // 秒杀
    @GetMapping("/seckill/list")
    public R<List<Seckill>> seckills() {
        return R.ok(seckillService.adminList());
    }

    @PostMapping("/seckill/save")
    public R<Seckill> saveSeckill(@Valid @RequestBody SeckillSaveRequest req) {
        return R.ok(seckillService.save(req));
    }

    @PostMapping("/seckill/delete/{id}")
    public R<Void> deleteSeckill(@PathVariable Long id) {
        seckillService.delete(id);
        return R.ok();
    }

    // 拼团
    @GetMapping("/groupbuy/list")
    public R<List<Groupbuy>> groupbuys() {
        return R.ok(groupbuyService.adminList());
    }

    @PostMapping("/groupbuy/save")
    public R<Groupbuy> saveGroupbuy(@Valid @RequestBody GroupbuySaveRequest req) {
        return R.ok(groupbuyService.save(req));
    }

    @PostMapping("/groupbuy/delete/{id}")
    public R<Void> deleteGroupbuy(@PathVariable Long id) {
        groupbuyService.delete(id);
        return R.ok();
    }

    @GetMapping("/groupbuy/teams")
    public R<List<GroupbuyTeam>> teams(@org.springframework.web.bind.annotation.RequestParam Long groupbuyId) {
        return R.ok(groupbuyService.activeTeams(groupbuyId));
    }

    // 活动位
    @GetMapping("/banner/list")
    public R<List<ActivityBanner>> banners() {
        return R.ok(bannerService.adminList());
    }

    @PostMapping("/banner/save")
    public R<ActivityBanner> saveBanner(@Valid @RequestBody BannerSaveRequest req) {
        return R.ok(bannerService.save(req));
    }

    @PostMapping("/banner/delete/{id}")
    public R<Void> deleteBanner(@PathVariable Long id) {
        bannerService.delete(id);
        return R.ok();
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("promotionCount", promotionService.adminList().size());
        res.put("seckillCount", seckillService.adminList().size());
        res.put("groupbuyCount", groupbuyService.adminList().size());
        res.put("bannerCount", bannerService.adminList().size());
        return R.ok(res);
    }
}
