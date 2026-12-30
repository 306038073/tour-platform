package com.tourism.marketing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.marketing.dto.PromotionSaveRequest;
import com.tourism.marketing.entity.Promotion;
import com.tourism.marketing.mapper.PromotionMapper;
import com.tourism.marketing.service.PromotionService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 促销实现。 */
@Service
public class PromotionServiceImpl implements PromotionService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final PromotionMapper mapper;

    public PromotionServiceImpl(PromotionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Promotion> publicList() {
        LocalDateTime now = LocalDateTime.now();
        return mapper.selectList(new LambdaQueryWrapper<Promotion>()
                .eq(Promotion::getStatus, 1)
                .le(Promotion::getStartTime, now)
                .ge(Promotion::getEndTime, now)
                .orderByAsc(Promotion::getThreshold));
    }

    @Override
    public List<Promotion> adminList() {
        return mapper.selectList(new LambdaQueryWrapper<Promotion>().orderByDesc(Promotion::getId));
    }

    @Override
    public Promotion save(PromotionSaveRequest req) {
        String type = req.getType() == null || req.getType().isBlank() ? "FULL_REDUCE" : req.getType().trim().toUpperCase();
        if (!List.of("FULL_REDUCE", "CASH", "DISCOUNT").contains(type)) {
            throw new BizException(400, "活动类型只支持 FULL_REDUCE / CASH / DISCOUNT");
        }
        LocalDateTime start = parse(req.getStartTime(), "开始时间");
        LocalDateTime end = parse(req.getEndTime(), "结束时间");
        if (!end.isAfter(start)) {
            throw new BizException(400, "结束时间必须晚于开始时间");
        }
        Promotion p = new Promotion();
        p.setName(req.getName().trim());
        p.setType(type);
        p.setThreshold(req.getThreshold() == null ? BigDecimal.ZERO : req.getThreshold());
        p.setFaceValue(req.getFaceValue());
        p.setDiscount(req.getDiscount());
        p.setOrderTypes(req.getOrderTypes() == null || req.getOrderTypes().isBlank() ? "TICKET" : req.getOrderTypes().trim().toUpperCase());
        p.setStartTime(start);
        p.setEndTime(end);
        p.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() != null) {
            Promotion old = mapper.selectById(req.getId());
            if (old == null) throw new BizException(404, "活动不存在");
            p.setId(old.getId());
            mapper.updateById(p);
            return mapper.selectById(p.getId());
        }
        mapper.insert(p);
        return mapper.selectById(p.getId());
    }

    @Override
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    @Override
    public BigDecimal bestDiscount(String orderType, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        BigDecimal best = BigDecimal.ZERO;
        for (Promotion p : publicList()) {
            String types = p.getOrderTypes() == null ? "" : p.getOrderTypes();
            boolean applicable = types.isBlank() || List.of(types.split(",")).stream().map(String::trim).anyMatch(t -> t.equalsIgnoreCase(orderType));
            if (!applicable) continue;
            BigDecimal d = calc(p, orderType, amount);
            if (d.compareTo(best) > 0) best = d;
        }
        return best.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calc(Promotion p, String orderType, BigDecimal amount) {
        BigDecimal threshold = p.getThreshold() == null ? BigDecimal.ZERO : p.getThreshold();
        if (amount.compareTo(threshold) < 0) return BigDecimal.ZERO;
        BigDecimal off;
        switch (p.getType()) {
            case "DISCOUNT" -> {
                BigDecimal rate = p.getDiscount() == null ? BigDecimal.ONE : p.getDiscount();
                off = amount.subtract(amount.multiply(rate));
            }
            default -> off = p.getFaceValue() == null ? BigDecimal.ZERO : p.getFaceValue();
        }
        return off.max(BigDecimal.ZERO).min(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static LocalDateTime parse(String s, String label) {
        try {
            return LocalDateTime.parse(s.trim(), DT);
        } catch (Exception e) {
            throw new BizException(400, label + "格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
