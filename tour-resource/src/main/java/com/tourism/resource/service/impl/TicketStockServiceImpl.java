package com.tourism.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.resource.dto.StockLockResult;
import com.tourism.resource.dto.StockPreDeductRequest;
import com.tourism.resource.dto.StockReleaseRequest;
import com.tourism.resource.dto.StockSetRequest;
import com.tourism.resource.entity.TicketStock;
import com.tourism.resource.entity.TicketStockLog;
import com.tourism.resource.mapper.TicketStockLogMapper;
import com.tourism.resource.mapper.TicketStockMapper;
import com.tourism.resource.service.TicketStockService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 票种分时库存服务实现。
 *
 * <p>并发安全做法（M3 下单会调用）：
 * <ul>
 *   <li>预扣：UPDATE ... SET sold = sold + qty WHERE id = ? AND sold + qty &lt;= total（单条 SQL 原子的，不需要先查再改）</li>
 *   <li>幂等：Redis key 记录 orderNo 的预扣结果（24h），同一 orderNo 重复调用直接返回成功</li>
 *   <li>释放：同样先查 Redis 幂等标记，再 sold = sold - qty（不小于 0）</li>
 *   <li>库存流水写入 t_ticket_stock_log 供对账</li>
 * </ul>
 */
@Service
public class TicketStockServiceImpl implements TicketStockService {

    public static final int ERR_NOT_FOUND = 20401;
    public static final int ERR_BAD_PARAM = 20402;

    private static final String LOCK_PREFIX = "stock:lock:";
    private static final String RELEASED_PREFIX = "stock:released:";

    private final TicketStockMapper mapper;
    private final TicketStockLogMapper logMapper;
    private final StringRedisTemplate redis;

    public TicketStockServiceImpl(TicketStockMapper mapper, TicketStockLogMapper logMapper, StringRedisTemplate redis) {
        this.mapper = mapper;
        this.logMapper = logMapper;
        this.redis = redis;
    }

    @Override
    public TicketStock set(StockSetRequest req) {
        LocalDate date = parseDate(req.getStockDate());
        String slot = (req.getSlot() == null || req.getSlot().isBlank()) ? "ALL" : req.getSlot().trim();
        TicketStock old = findOne(req.getTicketTypeId(), date, slot);
        if (old == null) {
            TicketStock s = new TicketStock();
            s.setTicketTypeId(req.getTicketTypeId());
            s.setStockDate(date);
            s.setSlot(slot);
            s.setSlotName(req.getSlotName() == null ? "全天" : req.getSlotName());
            s.setTotal(req.getTotal());
            s.setSold(0);
            s.setPrice(req.getPrice());
            s.setVersion(0);
            s.setDeleted(0);
            mapper.insert(s);
            return s;
        }
        old.setTotal(req.getTotal());
        if (req.getPrice() != null) {
            old.setPrice(req.getPrice());
        }
        mapper.updateById(old);
        return mapper.selectById(old.getId());
    }

    @Override
    public List<TicketStock> listByTicket(Long ticketTypeId, LocalDate date) {
        LambdaQueryWrapper<TicketStock> q = new LambdaQueryWrapper<>();
        q.eq(TicketStock::getTicketTypeId, ticketTypeId);
        if (date != null) {
            q.eq(TicketStock::getStockDate, date);
        }
        q.orderByAsc(TicketStock::getStockDate).orderByAsc(TicketStock::getSlot);
        return mapper.selectList(q);
    }

    @Override
    public List<TicketStock> publicCalendar(Long ticketTypeId, LocalDate from, int days) {
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end = start.plusDays(Math.max(1, days) - 1L);
        LambdaQueryWrapper<TicketStock> q = new LambdaQueryWrapper<>();
        q.eq(TicketStock::getTicketTypeId, ticketTypeId)
                .between(TicketStock::getStockDate, start, end)
                .orderByAsc(TicketStock::getStockDate).orderByAsc(TicketStock::getSlot);
        List<TicketStock> rows = mapper.selectList(q);
        // 只返回剩余（不把 sold 暴露为可写字段也没关系，这里保留原字段；前端用 total-sold 即可）
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StockLockResult preDeduct(StockPreDeductRequest req) {
        LocalDate date = parseDate(req.getStockDate());
        String slot = (req.getSlot() == null || req.getSlot().isBlank()) ? "ALL" : req.getSlot().trim();
        String lockKey = LOCK_PREFIX + req.getOrderNo() + ":" + req.getTicketTypeId() + ":" + date + ":" + slot;
        // 幂等：同一 orderNo 已预扣过 → 直接返回成功
        if (Boolean.TRUE.equals(redis.hasKey(lockKey))) {
            TicketStock cur = findOne(req.getTicketTypeId(), date, slot);
            return new StockLockResult(true, "已预扣（幂等）", cur == null ? null : cur.getTotal() - cur.getSold());
        }
        TicketStock stock = findOne(req.getTicketTypeId(), date, slot);
        if (stock == null) {
            return new StockLockResult(false, "该日期/时段没有可售库存", 0);
        }
        int qty = req.getQuantity();
        // 原子条件更新：UPDATE t_ticket_stock SET sold = sold + qty WHERE id=? AND sold + qty <= total
        int rows = mapper.update(null, new LambdaUpdateWrapper<TicketStock>()
                .eq(TicketStock::getId, stock.getId())
                .apply("sold + {0} <= total", qty)
                .setSql("sold = sold + " + qty)
                .setSql("version = version + 1"));
        if (rows == 0) {
            TicketStock cur = mapper.selectById(stock.getId());
            int remain = cur == null ? 0 : cur.getTotal() - cur.getSold();
            return new StockLockResult(false, "库存不足（剩余 " + remain + "）", remain);
        }
        // 幂等标记（24h）
        redis.opsForValue().set(lockKey, String.valueOf(qty), Duration.ofHours(24));
        writeLog(stock.getId(), stock.getTicketTypeId(), "PREDUCT", qty, req.getOrderNo(), "system", "预扣库存");
        TicketStock after = mapper.selectById(stock.getId());
        return new StockLockResult(true, "预扣成功", after.getTotal() - after.getSold());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StockLockResult release(StockReleaseRequest req) {
        LocalDate date = parseDate(req.getStockDate());
        String slot = (req.getSlot() == null || req.getSlot().isBlank()) ? "ALL" : req.getSlot().trim();
        String lockKey = LOCK_PREFIX + req.getOrderNo() + ":" + req.getTicketTypeId() + ":" + date + ":" + slot;
        String releasedKey = RELEASED_PREFIX + req.getOrderNo() + ":" + req.getTicketTypeId() + ":" + date + ":" + slot;
        // 幂等：已经释放过 → 直接成功
        if (Boolean.TRUE.equals(redis.hasKey(releasedKey))) {
            return new StockLockResult(true, "已释放（幂等）", remainingOf(req.getTicketTypeId(), date, slot));
        }
        if (!Boolean.TRUE.equals(redis.hasKey(lockKey))) {
            return new StockLockResult(false, "该订单没有对应的预扣记录，无法释放", remainingOf(req.getTicketTypeId(), date, slot));
        }
        TicketStock stock = findOne(req.getTicketTypeId(), date, slot);
        if (stock == null) {
            return new StockLockResult(false, "库存记录不存在", 0);
        }
        int qty = req.getQuantity();
        // 原子释放：sold = sold - qty，但不小于 0
        mapper.update(null, new LambdaUpdateWrapper<TicketStock>()
                .eq(TicketStock::getId, stock.getId())
                .apply("sold >= {0}", qty)
                .setSql("sold = sold - " + qty)
                .setSql("version = version + 1"));
        redis.delete(lockKey);
        redis.opsForValue().set(releasedKey, "1", Duration.ofHours(24));
        writeLog(stock.getId(), stock.getTicketTypeId(), "PREDUCT_RELEASE", -qty, req.getOrderNo(), "system", "释放预扣");
        return new StockLockResult(true, "释放成功", remainingOf(req.getTicketTypeId(), date, slot));
    }

    private int remainingOf(Long ticketTypeId, LocalDate date, String slot) {
        TicketStock cur = findOne(ticketTypeId, date, slot);
        return cur == null ? 0 : cur.getTotal() - cur.getSold();
    }

    private TicketStock findOne(Long ticketTypeId, LocalDate date, String slot) {
        return mapper.selectOne(new LambdaQueryWrapper<TicketStock>()
                .eq(TicketStock::getTicketTypeId, ticketTypeId)
                .eq(TicketStock::getStockDate, date)
                .eq(TicketStock::getSlot, slot)
                .last("LIMIT 1"));
    }

    private void writeLog(Long stockId, Long ticketTypeId, String type, int delta, String orderNo, String operator, String remark) {
        TicketStockLog log = new TicketStockLog();
        log.setStockId(stockId);
        log.setTicketTypeId(ticketTypeId);
        log.setChangeType(type);
        log.setDelta(delta);
        log.setOrderNo(orderNo);
        log.setOperator(operator);
        log.setRemark(remark);
        logMapper.insert(log);
    }

    private static LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            throw new BizException(ERR_BAD_PARAM, "日期格式应为 yyyy-MM-dd");
        }
    }
}
