package com.tourism.resource.service;

import com.tourism.resource.entity.FoodPackage;
import com.tourism.resource.entity.FoodShop;
import com.tourism.resource.entity.Merchant;

import java.util.List;
import java.util.Map;

/** 美食店铺/套餐/商户服务（管理端 CRUD + 用户端查询）。 */
public interface FoodService {
    List<FoodShop> publicShops(String city, String keyword);

    List<FoodShop> adminShops(String city, String keyword);

    FoodShop getShop(Long id);

    FoodShop saveShop(FoodShop shop);

    FoodShop updateShop(Long id, FoodShop shop);

    void deleteShop(Long id);

    List<FoodPackage> publicPackages(Long shopId);

    List<FoodPackage> adminPackages(Long shopId);

    FoodPackage getPackage(Long id);

    FoodPackage savePackage(FoodPackage pkg);

    FoodPackage updatePackage(Long id, FoodPackage pkg);

    void deletePackage(Long id);

    List<Merchant> adminMerchants(String type, Integer status);

    Merchant getMerchant(Long id);

    Merchant saveMerchant(Merchant m);

    Merchant updateMerchant(Long id, Merchant m);

    void deleteMerchant(Long id);

    /** 商户审核：通过/拒绝 */
    Merchant auditMerchant(Long id, boolean pass, String remark);
}
