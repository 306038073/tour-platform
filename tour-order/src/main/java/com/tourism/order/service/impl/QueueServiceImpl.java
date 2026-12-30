package com.tourism.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.order.entity.QueueTicket;
import com.tourism.order.enums.ErrorCodes;
import com.tourism.order.mapper.QueueTicketMapper;
import com.tourism.order.service.QueueService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 排队实现：号码 = 前缀字母 + 当日流水号（Redis INCR，按景区+日期分 key）。 */
@Service
public class QueueServiceImpl implements QueueService {

    private final QueueTicketMapper mapper;
    private final StringRedisTemplate redis;

    public QueueServiceImpl(QueueTicketMapper mapper, StringRedisTemplate redis) {
        this.mapper = mapper;
        this.redis = redis;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> take(Long userId, Long scenicId, Long spotId) {
        if (scenicId == null) throw new BizException(400, "景区ID不能为空");
        LocalDate today = LocalDate.now();
        QueueTicket exist = mapper.selectOne(new LambdaQueryWrapper<QueueTicket>()
                .eq(QueueTicket::getUserId, userId).eq(QueueTicket::getScenicId, scenicId)
                .eq(QueueTicket::getDateKey, today).in(QueueTicket::getStatus, 0, 1).last("LIMIT 1"));
        if (exist != null) {
            return withAhead(exist);
        }
        String key = "queue:seq:" + scenicId + ":" + today;
        Long seq = redis.opsForValue().increment(key);
        redis.expire(key, Duration.ofHours(24));
        // 如果 Redis 不可用/被清，兜底从 DB 取最大号
        if (seq == null) {
            Long cnt = mapper.selectCount(new LambdaQueryWrapper<QueueTicket>()
                    .eq(QueueTicket::getScenicId, scenicId).eq(QueueTicket::getDateKey, today));
            seq = (cnt == null ? 0 : cnt) + 1;
        }
        String prefix = String.valueOf((char) ('A' + (scenicId % 4)));
        QueueTicket q = new QueueTicket();
        q.setQueueNo(prefix + String.format("%03d", seq));
        q.setScenicId(scenicId);
        q.setSpotId(spotId);
        q.setUserId(userId);
        q.setStatus(0);
        q.setDateKey(today);
        mapper.insert(q);
        return withAhead(mapper.selectById(q.getId()));
    }

    @Override
    public QueueTicket my(Long userId) {
        QueueTicket q = mapper.selectOne(new LambdaQueryWrapper<QueueTicket>()
                .eq(QueueTicket::getUserId, userId).eq(QueueTicket::getDateKey, LocalDate.now())
                .in(QueueTicket::getStatus, 0, 1).orderByDesc(QueueTicket::getId).last("LIMIT 1"));
        return q == null ? null : fillAhead(q);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QueueTicket callNext(Long scenicId) {
        QueueTicket next = mapper.selectOne(new LambdaQueryWrapper<QueueTicket>()
                .eq(QueueTicket::getScenicId, scenicId).eq(QueueTicket::getDateKey, LocalDate.now())
                .eq(QueueTicket::getStatus, 0).orderByAsc(QueueTicket::getId).last("LIMIT 1"));
        if (next == null) return null;
        int rows = mapper.update(null, new LambdaUpdateWrapper<QueueTicket>()
                .eq(QueueTicket::getId, next.getId()).eq(QueueTicket::getStatus, 0)
                .set(QueueTicket::getStatus, 1).set(QueueTicket::getCallTime, LocalDateTime.now()));
        return rows == 0 ? null : fillAhead(mapper.selectById(next.getId()));
    }

    @Override
    public QueueTicket pass(Long id, Long userId) {
        QueueTicket q = mustFind(id, userId);
        if (q.getStatus() != 1) throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "只有已叫号的排队可以过号");
        mapper.update(null, new LambdaUpdateWrapper<QueueTicket>()
                .eq(QueueTicket::getId, id).eq(QueueTicket::getStatus, 1).set(QueueTicket::getStatus, 2));
        return mapper.selectById(id);
    }

    @Override
    public QueueTicket cancel(Long id, Long userId) {
        QueueTicket q = mustFind(id, userId);
        if (q.getStatus() != 0) throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "只有等待中的排队可以取消");
        mapper.update(null, new LambdaUpdateWrapper<QueueTicket>()
                .eq(QueueTicket::getId, id).eq(QueueTicket::getStatus, 0).set(QueueTicket::getStatus, 3));
        return mapper.selectById(id);
    }

    @Override
    public List<QueueTicket> list(Long scenicId) {
        List<QueueTicket> list = mapper.selectList(new LambdaQueryWrapper<QueueTicket>()
                .eq(QueueTicket::getScenicId, scenicId).eq(QueueTicket::getDateKey, LocalDate.now())
                .in(QueueTicket::getStatus, 0, 1).orderByAsc(QueueTicket::getId));
        for (QueueTicket q : list) fillAhead(q);
        return list;
    }

    private QueueTicket mustFind(Long id, Long userId) {
        QueueTicket q = mapper.selectById(id);
        if (q == null) throw new BizException(ErrorCodes.QUEUE_NOT_FOUND, "排队号不存在");
        if (userId != null && !q.getUserId().equals(userId)) {
            throw new BizException(ErrorCodes.ORDER_FORBIDDEN, "不能操作他人的排队号");
        }
        return q;
    }

    private Map<String, Object> withAhead(QueueTicket q) {
        fillAhead(q);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ticket", q);
        res.put("queueNo", q.getQueueNo());
        res.put("ahead", q.getAheadCount());
        res.put("statusLabel", q.getStatus() == 0 ? "等待中" : q.getStatus() == 1 ? "已叫号，请前往" : q.getStatus() == 2 ? "已过号" : "已取消");
        return res;
    }

    /** 填充“前方还有几组”（仅等待中计算；已叫号为 0） */
    private QueueTicket fillAhead(QueueTicket q) {
        if (q.getStatus() == 0) {
            Long ahead = mapper.selectCount(new LambdaQueryWrapper<QueueTicket>()
                    .eq(QueueTicket::getScenicId, q.getScenicId()).eq(QueueTicket::getDateKey, q.getDateKey())
                    .eq(QueueTicket::getStatus, 0).lt(QueueTicket::getId, q.getId()));
            q.setAheadCount(ahead == null ? 0 : ahead.intValue());
        } else {
            q.setAheadCount(0);
        }
        q.setStatusLabel(q.getStatus() == 0 ? "等待中" : q.getStatus() == 1 ? "已叫号，请前往" : q.getStatus() == 2 ? "已过号" : "已取消");
        q.setDateText(q.getDateKey() == null ? null : q.getDateKey().format(DateTimeFormatter.ISO_DATE));
        return q;
    }
}
