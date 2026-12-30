package com.tourism.marketing.service;

import com.tourism.marketing.dto.JoinRequest;
import com.tourism.marketing.dto.SeckillSaveRequest;
import com.tourism.marketing.entity.Seckill;

import java.util.List;
import java.util.Map;

/** 限时秒杀服务。 */
public interface SeckillService {

    List<Seckill> publicList();

    List<Seckill> adminList();

    Seckill save(SeckillSaveRequest req);

    void delete(Long id);

    /** 抢购：校验时间/限购/库存（Redis 预扣 + DB 原子扣）→ 调 order 内部下单并支付 → 失败回滚 */
    Map<String, Object> grab(Long userId, Long seckillId, JoinRequest req);

    /** 我的秒杀订单号（Redis 记录：seckill:user:{id}:{uid} → orderNo） */
    Map<String, Object> myResult(Long userId, Long seckillId);
}
