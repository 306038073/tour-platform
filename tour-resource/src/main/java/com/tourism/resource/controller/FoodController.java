package com.tourism.resource.controller;

import com.tourism.common.result.R;
import com.tourism.resource.entity.FoodPackage;
import com.tourism.resource.entity.FoodShop;
import com.tourism.resource.entity.Merchant;
import com.tourism.resource.service.FoodService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 美食店铺/套餐/商户接口（食在本地 + 商户入驻审核）。 */
@RestController
@RequestMapping("/api/v1/resource")
public class FoodController {

    private final FoodService service;

    public FoodController(FoodService service) {
        this.service = service;
    }

    // ---------- 用户端：美食 ----------
    @GetMapping("/food/shop")
    public R<List<FoodShop>> shops(@RequestParam(required = false) String city,
                                   @RequestParam(required = false) String keyword) {
        return R.ok(service.publicShops(city, keyword));
    }

    @GetMapping("/food/shop/{id}")
    public R<FoodShop> shop(@PathVariable Long id) {
        return R.ok(service.getShop(id));
    }

    @GetMapping("/food/package")
    public R<List<FoodPackage>> packages(@RequestParam(required = false) Long shopId) {
        return R.ok(service.publicPackages(shopId));
    }

    @GetMapping("/food/package/{id}")
    public R<FoodPackage> packageDetail(@PathVariable Long id) {
        return R.ok(service.getPackage(id));
    }

    // ---------- 管理端：美食 ----------
    @GetMapping("/admin/food/shop")
    public R<List<FoodShop>> adminShops(@RequestParam(required = false) String city,
                                        @RequestParam(required = false) String keyword) {
        return R.ok(service.adminShops(city, keyword));
    }

    @PostMapping("/admin/food/shop")
    public R<FoodShop> createShop(@RequestBody FoodShop shop) {
        return R.ok(service.saveShop(shop));
    }

    @PutMapping("/admin/food/shop/{id}")
    public R<FoodShop> updateShop(@PathVariable Long id, @RequestBody FoodShop shop) {
        return R.ok(service.updateShop(id, shop));
    }

    @DeleteMapping("/admin/food/shop/{id}")
    public R<Void> deleteShop(@PathVariable Long id) {
        service.deleteShop(id);
        return R.ok();
    }

    @GetMapping("/admin/food/package")
    public R<List<FoodPackage>> adminPackages(@RequestParam(required = false) Long shopId) {
        return R.ok(service.adminPackages(shopId));
    }

    @PostMapping("/admin/food/package")
    public R<FoodPackage> createPackage(@RequestBody FoodPackage pkg) {
        return R.ok(service.savePackage(pkg));
    }

    @PutMapping("/admin/food/package/{id}")
    public R<FoodPackage> updatePackage(@PathVariable Long id, @RequestBody FoodPackage pkg) {
        return R.ok(service.updatePackage(id, pkg));
    }

    @DeleteMapping("/admin/food/package/{id}")
    public R<Void> deletePackage(@PathVariable Long id) {
        service.deletePackage(id);
        return R.ok();
    }

    // ---------- 管理端：商户 ----------
    @GetMapping("/admin/merchant")
    public R<List<Merchant>> merchants(@RequestParam(required = false) String type,
                                       @RequestParam(required = false) Integer status) {
        return R.ok(service.adminMerchants(type, status));
    }

    @GetMapping("/admin/merchant/{id}")
    public R<Merchant> merchant(@PathVariable Long id) {
        return R.ok(service.getMerchant(id));
    }

    @PostMapping("/admin/merchant")
    public R<Merchant> createMerchant(@RequestBody Merchant m) {
        return R.ok(service.saveMerchant(m));
    }

    @PutMapping("/admin/merchant/{id}")
    public R<Merchant> updateMerchant(@PathVariable Long id, @RequestBody Merchant m) {
        return R.ok(service.updateMerchant(id, m));
    }

    @DeleteMapping("/admin/merchant/{id}")
    public R<Void> deleteMerchant(@PathVariable Long id) {
        service.deleteMerchant(id);
        return R.ok();
    }

    /** 商户审核：pass=true 通过，false 拒绝 */
    @PostMapping("/admin/merchant/{id}/audit")
    public R<Merchant> audit(@PathVariable Long id,
                             @RequestParam boolean pass,
                             @RequestParam(required = false) String remark) {
        return R.ok(service.auditMerchant(id, pass, remark));
    }
}
