package com.tourism.order.service;

import com.tourism.order.dto.CouponSaveRequest;
import com.tourism.order.entity.CouponTemplate;
import com.tourism.order.entity.UserCoupon;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 优惠券服务：模板管理 + 领取 + 使用/返还 + 试算。 */
public interface CouponService {

    List<CouponTemplate> publicTemplates();

    List<CouponTemplate> adminTemplates();

    CouponTemplate saveTemplate(CouponSaveRequest req);

    void deleteTemplate(Long id);

    /** 用户领取一张券（发行量有限，原子扣减；同一用户同一模板限领 1 张） */
    UserCoupon receive(Long userId, Long templateId);

    /** 我的券（status 可选：0 未使用 1 已使用 2 已过期） */
    List<UserCoupon> myCoupons(Long userId, Integer status);

    /** 试算：返回该券对 totalAmount 能减多少（校验归属、有效期、门槛） */
    BigDecimal calcDiscount(Long userId, Long userCouponId, BigDecimal totalAmount);

    /** 下单时锁定券（0 → 1） */
    void markUsed(Long userId, Long userCouponId, String orderNo);

    /** 取消/超时订单返还券（1 → 0） */
    void release(Long userId, Long userCouponId, String orderNo);

    Map<String, Object> stats();
}
