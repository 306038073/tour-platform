package com.tourism.lodging.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.lodging.dto.HomestaySaveRequest;
import com.tourism.lodging.dto.RoomCalendarSetRequest;
import com.tourism.lodging.dto.RoomPreDeductRequest;
import com.tourism.lodging.dto.RoomPreDeductResult;
import com.tourism.lodging.dto.RoomTypeSaveRequest;
import com.tourism.lodging.entity.Homestay;
import com.tourism.lodging.entity.RoomCalendar;
import com.tourism.lodging.entity.RoomPriceLog;
import com.tourism.lodging.entity.RoomType;
import com.tourism.lodging.mapper.HomestayMapper;
import com.tourism.lodging.mapper.RoomCalendarMapper;
import com.tourism.lodging.mapper.RoomPriceLogMapper;
import com.tourism.lodging.mapper.RoomTypeMapper;
import com.tourism.lodging.service.LodgingService;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 住宿服务实现。
 *
 * <p>房态规则（M3 下单按这个来）：
 * <ul>
 *   <li>某天没建日历行 → 该天按房型的 basePrice / totalRooms 算（没有单独库存限制则视为可售 totalRooms 间）</li>
 *   <li>建了日历行 → 用该行的 total/price；没传 total 就沿用房型 totalRooms</li>
 *   <li>预扣：按入住~离店之间的每一天逐日 sold = sold + rooms（sold + rooms &lt;= total）；任一天不够则整天回滚</li>
 *   <li>幂等：Redis 记 orderNo；释放也是幂等</li>
 * </ul>
 */
@Service
public class LodgingServiceImpl implements LodgingService {

    public static final int ERR_HOMESTAY_NOT_FOUND = 30101;
    public static final int ERR_ROOM_NOT_FOUND = 30102;
    public static final int ERR_BAD_PARAM = 30103;

    private static final String LOCK_PREFIX = "stock:room:lock:";
    private static final String REL_PREFIX = "stock:room:released:";

    private final HomestayMapper homestayMapper;
    private final RoomTypeMapper roomTypeMapper;
    private final RoomCalendarMapper calendarMapper;
    private final RoomPriceLogMapper priceLogMapper;
    private final StringRedisTemplate redis;

    public LodgingServiceImpl(HomestayMapper homestayMapper, RoomTypeMapper roomTypeMapper,
                              RoomCalendarMapper calendarMapper, RoomPriceLogMapper priceLogMapper,
                              StringRedisTemplate redis) {
        this.homestayMapper = homestayMapper;
        this.roomTypeMapper = roomTypeMapper;
        this.calendarMapper = calendarMapper;
        this.priceLogMapper = priceLogMapper;
        this.redis = redis;
    }

    // ========================= 住宿 =========================

    @Override
    public List<Homestay> publicList(String city, String keyword) {
        return homestays(city, keyword, true);
    }

    @Override
    public List<Homestay> adminList(String city, String keyword) {
        return homestays(city, keyword, false);
    }

    private List<Homestay> homestays(String city, String keyword, boolean onlyOnline) {
        LambdaQueryWrapper<Homestay> q = new LambdaQueryWrapper<>();
        if (onlyOnline) {
            q.eq(Homestay::getStatus, 1);
        }
        if (city != null && !city.isBlank()) {
            q.eq(Homestay::getCity, city.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            q.and(w -> w.like(Homestay::getName, k).or().like(Homestay::getIntro, k));
        }
        q.orderByDesc(Homestay::getSort).orderByAsc(Homestay::getId);
        return homestayMapper.selectList(q);
    }

    @Override
    public Homestay detail(Long id) {
        Homestay h = homestayMapper.selectById(id);
        if (h == null) {
            throw new BizException(ERR_HOMESTAY_NOT_FOUND, "住宿不存在");
        }
        return h;
    }

    @Override
    public Homestay create(HomestaySaveRequest req) {
        Homestay h = new Homestay();
        BeanUtils.copyProperties(req, h);
        h.setType(req.getType() == null || req.getType().isBlank() ? "HOTEL" : req.getType());
        h.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        h.setSort(req.getSort() == null ? 0 : req.getSort());
        if (req.getRating() == null) {
            h.setRating(new BigDecimal("5.0"));
        }
        h.setDeleted(0);
        homestayMapper.insert(h);
        return homestayMapper.selectById(h.getId());
    }

    @Override
    public Homestay update(Long id, HomestaySaveRequest req) {
        detail(id);
        Homestay h = new Homestay();
        BeanUtils.copyProperties(req, h);
        h.setId(id);
        homestayMapper.updateById(h);
        return homestayMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        detail(id);
        homestayMapper.deleteById(id);
    }

    // ========================= 房型 =========================

    @Override
    public List<RoomType> publicRooms(Long homestayId) {
        LambdaQueryWrapper<RoomType> q = new LambdaQueryWrapper<>();
        if (homestayId != null) {
            q.eq(RoomType::getHomestayId, homestayId);
        }
        q.eq(RoomType::getStatus, 1).orderByDesc(RoomType::getSort).orderByAsc(RoomType::getId);
        return roomTypeMapper.selectList(q);
    }

    @Override
    public List<RoomType> adminRooms(Long homestayId) {
        LambdaQueryWrapper<RoomType> q = new LambdaQueryWrapper<>();
        if (homestayId != null) {
            q.eq(RoomType::getHomestayId, homestayId);
        }
        q.orderByDesc(RoomType::getSort).orderByAsc(RoomType::getId);
        return roomTypeMapper.selectList(q);
    }

    @Override
    public RoomType roomDetail(Long id) {
        RoomType r = roomTypeMapper.selectById(id);
        if (r == null) {
            throw new BizException(ERR_ROOM_NOT_FOUND, "房型不存在");
        }
        return r;
    }

    @Override
    public RoomType createRoom(RoomTypeSaveRequest req) {
        detail(req.getHomestayId());
        RoomType r = new RoomType();
        BeanUtils.copyProperties(req, r);
        r.setMaxGuests(req.getMaxGuests() == null ? 2 : req.getMaxGuests());
        r.setHasBreakfast(req.getHasBreakfast() == null ? 0 : req.getHasBreakfast());
        r.setTotalRooms(req.getTotalRooms() == null ? 0 : req.getTotalRooms());
        r.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        r.setSort(req.getSort() == null ? 0 : req.getSort());
        r.setDeleted(0);
        roomTypeMapper.insert(r);
        return roomTypeMapper.selectById(r.getId());
    }

    @Override
    public RoomType updateRoom(Long id, RoomTypeSaveRequest req) {
        roomDetail(id);
        detail(req.getHomestayId());
        RoomType r = new RoomType();
        BeanUtils.copyProperties(req, r);
        r.setId(id);
        roomTypeMapper.updateById(r);
        return roomTypeMapper.selectById(id);
    }

    @Override
    public void deleteRoom(Long id) {
        roomDetail(id);
        roomTypeMapper.deleteById(id);
    }

    // ========================= 房态日历 =========================

    @Override
    public List<RoomCalendar> calendar(Long roomTypeId, LocalDate from, int days) {
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end = start.plusDays(Math.max(1, days) - 1L);
        return calendarMapper.selectList(new LambdaQueryWrapper<RoomCalendar>()
                .eq(RoomCalendar::getRoomTypeId, roomTypeId)
                .between(RoomCalendar::getStayDate, start, end)
                .orderByAsc(RoomCalendar::getStayDate));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<RoomCalendar> setCalendar(RoomCalendarSetRequest req) {
        RoomType rt = roomDetail(req.getRoomTypeId());
        LocalDate start = parseDate(req.getStartDate());
        LocalDate end = (req.getEndDate() == null || req.getEndDate().isBlank()) ? start : parseDate(req.getEndDate());
        if (end.isBefore(start)) {
            throw new BizException(ERR_BAD_PARAM, "结束日期不能早于开始日期");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > 90) {
            throw new BizException(ERR_BAD_PARAM, "一次最多批量设置 90 天");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BizException(ERR_BAD_PARAM, "不能设置过去的日期");
        }
        List<RoomCalendar> out = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            RoomCalendar old = calendarMapper.selectOne(new LambdaQueryWrapper<RoomCalendar>()
                    .eq(RoomCalendar::getRoomTypeId, rt.getId()).eq(RoomCalendar::getStayDate, d).last("LIMIT 1"));
            BigDecimal newPrice = req.getPrice() != null ? req.getPrice() : (old != null ? old.getPrice() : rt.getBasePrice());
            if (old == null) {
                RoomCalendar c = new RoomCalendar();
                c.setRoomTypeId(rt.getId());
                c.setStayDate(d);
                c.setTotal(req.getTotal() != null ? req.getTotal() : (rt.getTotalRooms() == null ? 0 : rt.getTotalRooms()));
                c.setSold(0);
                c.setPrice(newPrice);
                c.setVersion(0);
                c.setDeleted(0);
                calendarMapper.insert(c);
                out.add(calendarMapper.selectById(c.getId()));
            } else {
                BigDecimal oldPrice = old.getPrice();
                if (req.getTotal() != null) {
                    old.setTotal(req.getTotal());
                }
                if (req.getPrice() != null) {
                    old.setPrice(req.getPrice());
                }
                calendarMapper.updateById(old);
                if (oldPrice != null && req.getPrice() != null && oldPrice.compareTo(req.getPrice()) != 0) {
                    RoomPriceLog log = new RoomPriceLog();
                    log.setRoomTypeId(rt.getId());
                    log.setStayDate(d);
                    log.setOldPrice(oldPrice);
                    log.setNewPrice(req.getPrice());
                    log.setOperator("admin");
                    log.setRemark(req.getRemark() == null ? "" : req.getRemark());
                    priceLogMapper.insert(log);
                }
                out.add(calendarMapper.selectById(old.getId()));
            }
        }
        return out;
    }

    // ========================= 预扣 / 释放 =========================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoomPreDeductResult preDeduct(RoomPreDeductRequest req) {
        RoomType rt = roomDetail(req.getRoomTypeId());
        LocalDate in = parseDate(req.getCheckIn());
        LocalDate out = parseDate(req.getCheckOut());
        int nights = (int) ChronoUnit.DAYS.between(in, out);
        if (nights <= 0) {
            throw new BizException(ERR_BAD_PARAM, "离店日期必须晚于入住日期");
        }
        if (nights > 30) {
            throw new BizException(ERR_BAD_PARAM, "单次最多预订 30 晚");
        }
        String key = req.getOrderNo() + ":" + rt.getId() + ":" + in + ":" + out;
        String lockKey = LOCK_PREFIX + key;
        if (Boolean.TRUE.equals(redis.hasKey(lockKey))) {
            return new RoomPreDeductResult(true, "已预扣（幂等）", nights, BigDecimal.ZERO, List.of());
        }
        List<String> detail = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;
        // 逐天：没日历行则按房型默认（库存=totalRooms，价=basePrice）
        for (LocalDate d = in; d.isBefore(out); d = d.plusDays(1)) {
            RoomCalendar c = calendarMapper.selectOne(new LambdaQueryWrapper<RoomCalendar>()
                    .eq(RoomCalendar::getRoomTypeId, rt.getId()).eq(RoomCalendar::getStayDate, d).last("LIMIT 1"));
            int dayTotal;
            BigDecimal dayPrice;
            Long calendarId;
            if (c == null) {
                dayTotal = rt.getTotalRooms() == null ? 0 : rt.getTotalRooms();
                dayPrice = rt.getBasePrice();
                calendarId = null;
            } else {
                dayTotal = c.getTotal();
                dayPrice = c.getPrice();
                calendarId = c.getId();
            }
            // 该天已售 = 有日历行取 sold；无日历行视为 0
            int sold = c == null ? 0 : c.getSold();
            if (sold + req.getRooms() > dayTotal) {
                throw new BizException(30201, d + " 房量不足（剩余 " + Math.max(0, dayTotal - sold) + " 间），本单未扣减");
            }
            if (calendarId == null) {
                // 没建日历行 → 当天建一行再扣
                RoomCalendar nc = new RoomCalendar();
                nc.setRoomTypeId(rt.getId());
                nc.setStayDate(d);
                nc.setTotal(dayTotal);
                nc.setSold(req.getRooms());
                nc.setPrice(dayPrice);
                nc.setVersion(1);
                nc.setDeleted(0);
                calendarMapper.insert(nc);
                calendarId = nc.getId();
            } else {
                int rows = calendarMapper.update(null, new LambdaUpdateWrapper<RoomCalendar>()
                        .eq(RoomCalendar::getId, calendarId)
                        .apply("sold + {0} <= total", req.getRooms())
                        .setSql("sold = sold + " + req.getRooms())
                        .setSql("version = version + 1"));
                if (rows == 0) {
                    throw new BizException(30201, d + " 房量不足，本单未扣减");
                }
            }
            totalPrice = totalPrice.add(dayPrice == null ? BigDecimal.ZERO : dayPrice.multiply(BigDecimal.valueOf(req.getRooms())));
            detail.add(d + "|" + (dayPrice == null ? "-" : dayPrice.toPlainString()) + "|剩余" + (dayTotal - sold - req.getRooms()));
        }
        redis.opsForValue().set(lockKey, String.valueOf(req.getRooms()), Duration.ofHours(24));
        return new RoomPreDeductResult(true, "预扣成功", nights, totalPrice, detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RoomPreDeductResult release(RoomPreDeductRequest req) {
        RoomType rt = roomDetail(req.getRoomTypeId());
        LocalDate in = parseDate(req.getCheckIn());
        LocalDate out = parseDate(req.getCheckOut());
        int nights = (int) ChronoUnit.DAYS.between(in, out);
        String key = req.getOrderNo() + ":" + rt.getId() + ":" + in + ":" + out;
        String lockKey = LOCK_PREFIX + key;
        String relKey = REL_PREFIX + key;
        if (Boolean.TRUE.equals(redis.hasKey(relKey))) {
            return new RoomPreDeductResult(true, "已释放（幂等）", nights, BigDecimal.ZERO, List.of());
        }
        if (!Boolean.TRUE.equals(redis.hasKey(lockKey))) {
            throw new BizException(30202, "该订单没有对应的房态预扣记录，无法释放");
        }
        for (LocalDate d = in; d.isBefore(out); d = d.plusDays(1)) {
            calendarMapper.update(null, new LambdaUpdateWrapper<RoomCalendar>()
                    .eq(RoomCalendar::getRoomTypeId, rt.getId())
                    .eq(RoomCalendar::getStayDate, d)
                    .apply("sold >= {0}", req.getRooms())
                    .setSql("sold = sold - " + req.getRooms())
                    .setSql("version = version + 1"));
        }
        redis.delete(lockKey);
        redis.opsForValue().set(relKey, "1", Duration.ofHours(24));
        return new RoomPreDeductResult(true, "释放成功", nights, BigDecimal.ZERO, List.of());
    }

    private static LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            throw new BizException(ERR_BAD_PARAM, "日期格式应为 yyyy-MM-dd");
        }
    }
}
