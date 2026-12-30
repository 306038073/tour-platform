package com.tourism.marketing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.marketing.dto.JoinRequest;
import com.tourism.marketing.dto.SeckillSaveRequest;
import com.tourism.marketing.entity.Seckill;
import com.tourism.marketing.feign.OrderClient;
import com.tourism.marketing.mapper.SeckillMapper;
import com.tourism.marketing.service.SeckillService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 秒杀实现：DB 条件更新（sold + 1 <= total_stock）保证不超卖；Redis 做每人限购与结果缓存。 */
@Service
public class SeckillServiceImpl implements SeckillService {

    private static final Logger log = LoggerFactory.getLogger(SeckillServiceImpl.class);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final int ERR_NOT_START = 40601;
    public static final int ERR_ENDED = 40602;
    public static final int ERR_SOLD_OUT = 40603;
    public static final int ERR_LIMIT = 40604;

    private final SeckillMapper mapper;
    private final OrderClient orderClient;
    private final StringRedisTemplate redis;

    public SeckillServiceImpl(SeckillMapper mapper, OrderClient orderClient, StringRedisTemplate redis) {
        this.mapper = mapper;
        this.orderClient = orderClient;
        this.redis = redis;
    }

    @Override
    public List<Seckill> publicList() {
        LocalDateTime now = LocalDateTime.now();
        return mapper.selectList(new LambdaQueryWrapper<Seckill>().eq(Seckill::getStatus, 1).ge(Seckill::getEndTime, now).orderByAsc(Seckill::getStartTime));
    }

    @Override
    public List<Seckill> adminList() {
        return mapper.selectList(new LambdaQueryWrapper<Seckill>().orderByDesc(Seckill::getId));
    }

    @Override
    public Seckill save(SeckillSaveRequest req) {
        LocalDateTime start = parse(req.getStartTime(), "开始时间");
        LocalDateTime end = parse(req.getEndTime(), "结束时间");
        if (!end.isAfter(start)) throw new BizException(400, "结束时间必须晚于开始时间");
        if (req.getSeckillPrice().compareTo(BigDecimal.ZERO) < 0) throw new BizException(400, "秒杀价不能为负");
        Seckill s = new Seckill();
        s.setName(req.getName().trim());
        s.setTicketTypeId(req.getTicketTypeId());
        s.setSeckillPrice(req.getSeckillPrice());
        s.setTotalStock(req.getTotalStock());
        s.setPerUser(req.getPerUser() == null || req.getPerUser() < 1 ? 1 : req.getPerUser());
        s.setStartTime(start);
        s.setEndTime(end);
        s.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() != null) {
            Seckill old = mapper.selectById(req.getId());
            if (old == null) throw new BizException(404, "秒杀活动不存在");
            s.setId(old.getId());
            s.setSold(old.getSold());
            mapper.updateById(s);
            return mapper.selectById(s.getId());
        }
        s.setSold(0);
        mapper.insert(s);
        return mapper.selectById(s.getId());
    }

    @Override
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    @Override
    public Map<String, Object> grab(Long userId, Long seckillId, JoinRequest req) {
        Seckill s = mapper.selectById(seckillId);
        if (s == null || s.getStatus() == null || s.getStatus() != 1) throw new BizException(404, "秒杀活动不存在或已停用");
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(s.getStartTime())) throw new BizException(ERR_NOT_START, "秒杀还未开始");
        if (now.isAfter(s.getEndTime())) throw new BizException(ERR_ENDED, "秒杀已结束");
        String limitKey = "seckill:limit:" + seckillId + ":" + userId;
        String resultKey = "seckill:result:" + seckillId + ":" + userId;
        // 幂等：同一用户已抢到过 → 直接返回上次结果
        String prev = redis.opsForValue().get(resultKey);
        if (prev != null) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("seckillId", seckillId);
            res.put("orderNo", prev);
            res.put("idempotent", true);
            res.put("message", "已抢到该秒杀票（幂等返回）");
            return res;
        }
        Long used = redis.opsForValue().increment(limitKey);
        if (used != null && used > s.getPerUser()) {
            redis.delete(limitKey);
            throw new BizException(ERR_LIMIT, "每人限购 " + s.getPerUser() + " 张，你已抢过");
        }
        // DB 原子扣库存：sold + 1 <= total_stock
        int rows = mapper.update(null, new LambdaUpdateWrapper<Seckill>()
                .eq(Seckill::getId, seckillId)
                .apply("sold + 1 <= total_stock")
                .setSql("sold = sold + 1"));
        if (rows == 0) {
            redis.delete(limitKey);
            throw new BizException(ERR_SOLD_OUT, "手慢了，秒杀票已抢完");
        }
        // 调 order 内部下单并支付（用秒杀价）
        Map<String, Object> body = new HashMap<>();
        body.put("orderType", "TICKET");
        body.put("items", List.of(Map.of("bizId", s.getTicketTypeId(), "useDate", req.getUseDate(), "slot", req.getSlot() == null ? "ALL" : req.getSlot(), "quantity", 1)));
        body.put("contactName", req.getContactName());
        body.put("contactPhone", req.getContactPhone());
        body.put("remark", "秒杀:" + s.getName());
        body.put("priceOverride", s.getSeckillPrice());
        String orderNo;
        try {
            R<Map<String, Object>> r = orderClient.createAndPay(userId, body);
            if (r == null || r.getCode() != 200 || r.getData() == null) {
                throw new IllegalStateException("order 返回失败: " + (r == null ? "null" : r.getMessage()));
            }
            orderNo = String.valueOf(((Map<?, ?>) r.getData()).get("orderNo"));
        } catch (Exception e) {
            log.warn("秒杀下单失败，回滚库存: {}", e.getMessage());
            mapper.update(null, new LambdaUpdateWrapper<Seckill>().eq(Seckill::getId, seckillId).apply("sold > 0").setSql("sold = sold - 1"));
            redis.delete(limitKey);
            throw new BizException(40605, "下单失败（库存/服务异常），请稍后再试：" + e.getMessage());
        }
        redis.opsForValue().set(resultKey, orderNo, Duration.ofHours(24));
        redis.opsForValue().set(limitKey, "1", Duration.ofHours(24));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("seckillId", seckillId);
        res.put("orderNo", orderNo);
        res.put("idempotent", false);
        res.put("seckillPrice", s.getSeckillPrice());
        res.put("payUrl", "/api/v1/order/" + orderNo);
        res.put("message", "秒杀成功，已自动创建并支付订单");
        return res;
    }

    @Override
    public Map<String, Object> myResult(Long userId, Long seckillId) {
        Map<String, Object> res = new LinkedHashMap<>();
        String orderNo = redis.opsForValue().get("seckill:result:" + seckillId + ":" + userId);
        res.put("orderNo", orderNo);
        res.put("grabbed", orderNo != null);
        return res;
    }

    private static LocalDateTime parse(String s, String label) {
        try {
            return LocalDateTime.parse(s.trim(), DT);
        } catch (Exception e) {
            throw new BizException(400, label + "格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
