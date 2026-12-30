package com.tourism.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.resource.entity.FoodPackage;
import com.tourism.resource.entity.FoodShop;
import com.tourism.resource.entity.Merchant;
import com.tourism.resource.mapper.FoodPackageMapper;
import com.tourism.resource.mapper.FoodShopMapper;
import com.tourism.resource.mapper.MerchantMapper;
import com.tourism.resource.service.FoodService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 美食店铺/套餐/商户服务实现。 */
@Service
public class FoodServiceImpl implements FoodService {

    public static final int ERR_SHOP_NOT_FOUND = 20501;
    public static final int ERR_PACKAGE_NOT_FOUND = 20502;
    public static final int ERR_MERCHANT_NOT_FOUND = 20503;

    private final FoodShopMapper shopMapper;
    private final FoodPackageMapper packageMapper;
    private final MerchantMapper merchantMapper;

    public FoodServiceImpl(FoodShopMapper shopMapper, FoodPackageMapper packageMapper, MerchantMapper merchantMapper) {
        this.shopMapper = shopMapper;
        this.packageMapper = packageMapper;
        this.merchantMapper = merchantMapper;
    }

    @Override
    public List<FoodShop> publicShops(String city, String keyword) {
        return shops(city, keyword, true);
    }

    @Override
    public List<FoodShop> adminShops(String city, String keyword) {
        return shops(city, keyword, false);
    }

    private List<FoodShop> shops(String city, String keyword, boolean onlyOnline) {
        LambdaQueryWrapper<FoodShop> q = new LambdaQueryWrapper<>();
        if (onlyOnline) {
            q.eq(FoodShop::getStatus, 1);
        }
        if (city != null && !city.isBlank()) {
            q.eq(FoodShop::getCity, city.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            q.and(w -> w.like(FoodShop::getName, k).or().like(FoodShop::getSignature, k));
        }
        q.orderByDesc(FoodShop::getRating).orderByAsc(FoodShop::getId);
        return shopMapper.selectList(q);
    }

    @Override
    public FoodShop getShop(Long id) {
        FoodShop s = shopMapper.selectById(id);
        if (s == null) {
            throw new BizException(ERR_SHOP_NOT_FOUND, "店铺不存在");
        }
        return s;
    }

    @Override
    public FoodShop saveShop(FoodShop shop) {
        shop.setId(null);
        shop.setStatus(shop.getStatus() == null ? 1 : shop.getStatus());
        if (shop.getRating() == null) {
            shop.setRating(new java.math.BigDecimal("5.0"));
        }
        shop.setDeleted(0);
        shopMapper.insert(shop);
        return shopMapper.selectById(shop.getId());
    }

    @Override
    public FoodShop updateShop(Long id, FoodShop shop) {
        getShop(id);
        shop.setId(id);
        shopMapper.updateById(shop);
        return shopMapper.selectById(id);
    }

    @Override
    public void deleteShop(Long id) {
        getShop(id);
        shopMapper.deleteById(id);
    }

    @Override
    public List<FoodPackage> publicPackages(Long shopId) {
        return packages(shopId, true);
    }

    @Override
    public List<FoodPackage> adminPackages(Long shopId) {
        return packages(shopId, false);
    }

    private List<FoodPackage> packages(Long shopId, boolean onlyOnline) {
        LambdaQueryWrapper<FoodPackage> q = new LambdaQueryWrapper<>();
        if (shopId != null) {
            q.eq(FoodPackage::getShopId, shopId);
        }
        if (onlyOnline) {
            q.eq(FoodPackage::getStatus, 1);
        }
        q.orderByAsc(FoodPackage::getId);
        return packageMapper.selectList(q);
    }

    @Override
    public FoodPackage getPackage(Long id) {
        FoodPackage p = packageMapper.selectById(id);
        if (p == null) {
            throw new BizException(ERR_PACKAGE_NOT_FOUND, "美食套餐不存在");
        }
        return p;
    }

    @Override
    public FoodPackage savePackage(FoodPackage pkg) {
        if (shopMapper.selectById(pkg.getShopId()) == null) {
            throw new BizException(ERR_SHOP_NOT_FOUND, "所属店铺不存在");
        }
        pkg.setId(null);
        pkg.setStatus(pkg.getStatus() == null ? 1 : pkg.getStatus());
        pkg.setStockDaily(pkg.getStockDaily() == null ? 0 : pkg.getStockDaily());
        pkg.setDeleted(0);
        packageMapper.insert(pkg);
        return packageMapper.selectById(pkg.getId());
    }

    @Override
    public FoodPackage updatePackage(Long id, FoodPackage pkg) {
        getPackage(id);
        pkg.setId(id);
        packageMapper.updateById(pkg);
        return packageMapper.selectById(id);
    }

    @Override
    public void deletePackage(Long id) {
        getPackage(id);
        packageMapper.deleteById(id);
    }

    @Override
    public List<Merchant> adminMerchants(String type, Integer status) {
        LambdaQueryWrapper<Merchant> q = new LambdaQueryWrapper<>();
        if (type != null && !type.isBlank()) {
            q.eq(Merchant::getType, type.trim());
        }
        if (status != null) {
            q.eq(Merchant::getStatus, status);
        }
        q.orderByDesc(Merchant::getId);
        return merchantMapper.selectList(q);
    }

    @Override
    public Merchant getMerchant(Long id) {
        Merchant m = merchantMapper.selectById(id);
        if (m == null) {
            throw new BizException(ERR_MERCHANT_NOT_FOUND, "商户不存在");
        }
        return m;
    }

    @Override
    public Merchant saveMerchant(Merchant m) {
        m.setId(null);
        m.setStatus(0);
        m.setAuditRemark("");
        m.setDeleted(0);
        merchantMapper.insert(m);
        return merchantMapper.selectById(m.getId());
    }

    @Override
    public Merchant updateMerchant(Long id, Merchant m) {
        getMerchant(id);
        m.setId(id);
        // 商户资料修改不允许直接改审核状态（只能走审核接口）
        m.setStatus(null);
        merchantMapper.updateById(m);
        return merchantMapper.selectById(id);
    }

    @Override
    public void deleteMerchant(Long id) {
        getMerchant(id);
        merchantMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Merchant auditMerchant(Long id, boolean pass, String remark) {
        Merchant m = getMerchant(id);
        if (m.getStatus() != 0) {
            throw new BizException(20504, "该商户已审核过（当前状态 " + m.getStatus() + "）");
        }
        Merchant upd = new Merchant();
        upd.setId(id);
        upd.setStatus(pass ? 1 : 2);
        upd.setAuditRemark(remark == null ? "" : remark.trim());
        merchantMapper.updateById(upd);
        return merchantMapper.selectById(id);
    }
}
