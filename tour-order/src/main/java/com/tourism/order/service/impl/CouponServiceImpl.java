package com.tourism.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.order.dto.CouponSaveRequest;
import com.tourism.order.entity.CouponTemplate;
import com.tourism.order.entity.UserCoupon;
import com.tourism.order.enums.ErrorCodes;
import com.tourism.order.mapper.CouponTemplateMapper;
import com.tourism.order.mapper.UserCouponMapper;
import com.tourism.order.service.CouponService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 优惠券实现。 */
@Service
public class CouponServiceImpl implements CouponService {

    private final CouponTemplateMapper templateMapper;
    private final UserCouponMapper userCouponMapper;

    public CouponServiceImpl(CouponTemplateMapper templateMapper, UserCouponMapper userCouponMapper) {
        this.templateMapper = templateMapper;
        this.userCouponMapper = userCouponMapper;
    }

    @Override
    public List<CouponTemplate> publicTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<CouponTemplate>()
                .eq(CouponTemplate::getStatus, 1)
                .orderByDesc(CouponTemplate::getId));
    }

    @Override
    public List<CouponTemplate> adminTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<CouponTemplate>().orderByDesc(CouponTemplate::getId));
    }

    @Override
    public CouponTemplate saveTemplate(CouponSaveRequest req) {
        String type = req.getType() == null || req.getType().isBlank() ? "FULL_REDUCE" : req.getType().trim().toUpperCase();
        if (!List.of("FULL_REDUCE", "DISCOUNT", "CASH").contains(type)) {
            throw new BizException(400, "券类型只支持 FULL_REDUCE / DISCOUNT / CASH");
        }
        if (req.getTotalCount() == null || req.getTotalCount() < 0) {
            throw new BizException(400, "发行总量不能为负");
        }
        CouponTemplate t = new CouponTemplate();
        t.setName(req.getName().trim());
        t.setType(type);
        t.setFaceValue(req.getFaceValue());
        t.setThreshold(req.getThreshold() == null ? BigDecimal.ZERO : req.getThreshold());
        t.setDiscount(req.getDiscount());
        t.setTotalCount(req.getTotalCount());
        t.setValidDays(req.getValidDays() == null ? 7 : Math.max(1, req.getValidDays()));
        t.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() != null) {
            CouponTemplate old = templateMapper.selectById(req.getId());
            if (old == null) throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券模板不存在");
            t.setId(old.getId());
            t.setReceivedCount(old.getReceivedCount());
            templateMapper.updateById(t);
            return templateMapper.selectById(t.getId());
        }
        t.setReceivedCount(0);
        templateMapper.insert(t);
        return templateMapper.selectById(t.getId());
    }

    @Override
    public void deleteTemplate(Long id) {
        templateMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserCoupon receive(Long userId, Long templateId) {
        CouponTemplate t = templateMapper.selectById(templateId);
        if (t == null || t.getStatus() == null || t.getStatus() != 1) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券不存在或已停用");
        }
        Long have = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getTemplateId, templateId).eq(UserCoupon::getUserId, userId));
        if (have != null && have > 0) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "每人限领 1 张，你已领取过");
        }
        int rows = templateMapper.update(null, new LambdaUpdateWrapper<CouponTemplate>()
                .eq(CouponTemplate::getId, templateId)
                .apply("received_count < total_count")
                .setSql("received_count = received_count + 1"));
        if (rows == 0) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券已被领完");
        }
        UserCoupon uc = new UserCoupon();
        uc.setTemplateId(templateId);
        uc.setUserId(userId);
        uc.setStatus(0);
        uc.setExpireTime(LocalDateTime.now().plusDays(t.getValidDays()));
        userCouponMapper.insert(uc);
        return fill(userCouponMapper.selectById(uc.getId()));
    }

    @Override
    public List<UserCoupon> myCoupons(Long userId, Integer status) {
        List<UserCoupon> list = userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .orderByDesc(UserCoupon::getId));
        List<UserCoupon> out = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (UserCoupon uc : list) {
            // 过期自动标记（读时惰性修正，避免定时任务遗漏）
            if (uc.getStatus() != null && uc.getStatus() == 0 && uc.getExpireTime() != null && now.isAfter(uc.getExpireTime())) {
                uc.setStatus(2);
                userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                        .eq(UserCoupon::getId, uc.getId()).eq(UserCoupon::getStatus, 0).set(UserCoupon::getStatus, 2));
            }
            fill(uc);
            if (status == null || status.equals(uc.getStatus())) {
                out.add(uc);
            }
        }
        return out;
    }

    @Override
    public BigDecimal calcDiscount(Long userId, Long userCouponId, BigDecimal totalAmount) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null || !uc.getUserId().equals(userId)) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券不存在或不属于当前用户");
        }
        if (uc.getStatus() == null || uc.getStatus() != 0) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券已使用或已失效");
        }
        if (uc.getExpireTime() != null && LocalDateTime.now().isAfter(uc.getExpireTime())) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券已过期");
        }
        CouponTemplate t = templateMapper.selectById(uc.getTemplateId());
        if (t == null || t.getStatus() == null || t.getStatus() != 1) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券已停用");
        }
        BigDecimal threshold = t.getThreshold() == null ? BigDecimal.ZERO : t.getThreshold();
        if (totalAmount.compareTo(threshold) < 0) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "未达到使用门槛（满 " + threshold.stripTrailingZeros().toPlainString() + " 元可用）");
        }
        BigDecimal off = switch (t.getType()) {
            case "DISCOUNT" -> {
                BigDecimal rate = t.getDiscount() == null ? BigDecimal.ONE : t.getDiscount();
                yield totalAmount.subtract(totalAmount.multiply(rate));
            }
            default -> t.getFaceValue() == null ? BigDecimal.ZERO : t.getFaceValue();
        };
        off = off.max(BigDecimal.ZERO).min(totalAmount);
        return off.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public void markUsed(Long userId, Long userCouponId, String orderNo) {
        int rows = userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getStatus, 0)
                .set(UserCoupon::getStatus, 1)
                .set(UserCoupon::getOrderNo, orderNo)
                .set(UserCoupon::getUsedTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ErrorCodes.COUPON_INVALID, "优惠券已被使用");
        }
    }

    @Override
    public void release(Long userId, Long userCouponId, String orderNo) {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getStatus, 1)
                .eq(UserCoupon::getOrderNo, orderNo)
                .set(UserCoupon::getStatus, 0)
                .set(UserCoupon::getOrderNo, null)
                .set(UserCoupon::getUsedTime, null));
    }

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("templateCount", templateMapper.selectCount(null));
        res.put("userCouponCount", userCouponMapper.selectCount(null));
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (int s = 0; s <= 2; s++) {
            byStatus.put(String.valueOf(s), userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>().eq(UserCoupon::getStatus, s)));
        }
        res.put("userCouponByStatus", byStatus);
        return res;
    }

    /** 把模板信息填到用户券上，前端直接展示 */
    private UserCoupon fill(UserCoupon uc) {
        if (uc == null) return null;
        CouponTemplate t = templateMapper.selectById(uc.getTemplateId());
        if (t != null) {
            uc.setName(t.getName());
            uc.setType(t.getType());
            uc.setFaceValue(t.getFaceValue());
            uc.setThreshold(t.getThreshold());
            uc.setDiscount(t.getDiscount());
        }
        return uc;
    }

    /** 定时：把过期的未使用券标为已过期（每 10 分钟）；读时也会惰性修正 */
    @Scheduled(fixedDelay = 600000, initialDelay = 60000)
    public void expireCoupons() {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getStatus, 0)
                .lt(UserCoupon::getExpireTime, LocalDateTime.now())
                .set(UserCoupon::getStatus, 2));
    }
}
