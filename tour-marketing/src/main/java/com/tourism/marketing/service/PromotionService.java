package com.tourism.marketing.service;

import com.tourism.marketing.dto.PromotionSaveRequest;
import com.tourism.marketing.entity.Promotion;

import java.math.BigDecimal;
import java.util.List;

/** 促销活动服务（满减/立减/折扣）。 */
public interface PromotionService {

    List<Promotion> publicList();

    List<Promotion> adminList();

    Promotion save(PromotionSaveRequest req);

    void delete(Long id);

    /** 计算某订单类型+金额能用的最大促销优惠（不叠加，取最优）；无则 0 */
    BigDecimal bestDiscount(String orderType, BigDecimal amount);

    BigDecimal calc(Promotion p, String orderType, BigDecimal amount);
}
