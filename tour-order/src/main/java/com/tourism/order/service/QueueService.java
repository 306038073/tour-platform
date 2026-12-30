package com.tourism.order.service;

import com.tourism.order.entity.QueueTicket;

import java.util.List;
import java.util.Map;

/** 景区预约排队服务（Redis 计数器生成排队号）。 */
public interface QueueService {

    /** 取号（同一用户同景区同日只能有一个有效号） */
    Map<String, Object> take(Long userId, Long scenicId, Long spotId);

    /** 我的排队信息（返回当前号 + 前方还有几组） */
    QueueTicket my(Long userId);

    /** 管理员叫号（等待中最靠前的一个 → 已叫号），返回被叫号对象 */
    QueueTicket callNext(Long scenicId);

    /** 过号（已叫号 → 已过号） */
    QueueTicket pass(Long id, Long userId);

    /** 取消排队（等待 → 已取消） */
    QueueTicket cancel(Long id, Long userId);

    /** 某景区今日排队列表（管理员） */
    List<QueueTicket> list(Long scenicId);
}
