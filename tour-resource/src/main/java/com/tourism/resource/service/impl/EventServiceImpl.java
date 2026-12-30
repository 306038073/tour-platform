package com.tourism.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.resource.dto.EventSaveRequest;
import com.tourism.resource.entity.Scenic;
import com.tourism.resource.entity.ScenicEvent;
import com.tourism.resource.mapper.ScenicEventMapper;
import com.tourism.resource.mapper.ScenicMapper;
import com.tourism.resource.service.EventService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 景点活动服务实现（活动日历）。 */
@Service
public class EventServiceImpl implements EventService {

    public static final int ERR_NOT_FOUND = 20301;
    public static final int ERR_BAD_PARAM = 20302;
    private static final java.time.format.DateTimeFormatter FMT =
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ScenicEventMapper mapper;
    private final ScenicMapper scenicMapper;

    public EventServiceImpl(ScenicEventMapper mapper, ScenicMapper scenicMapper) {
        this.mapper = mapper;
        this.scenicMapper = scenicMapper;
    }

    @Override
    public ScenicEvent detail(Long id) {
        ScenicEvent e = mapper.selectById(id);
        if (e == null) {
            throw new BizException(ERR_NOT_FOUND, "活动不存在");
        }
        return e;
    }

    @Override
    public List<ScenicEvent> publicList(Long scenicId, LocalDate from, LocalDate to) {
        LambdaQueryWrapper<ScenicEvent> q = new LambdaQueryWrapper<>();
        q.eq(ScenicEvent::getStatus, 1);
        if (scenicId != null) {
            q.eq(ScenicEvent::getScenicId, scenicId);
        }
        if (from != null) {
            q.ge(ScenicEvent::getEndTime, from.atStartOfDay());
        }
        if (to != null) {
            q.le(ScenicEvent::getStartTime, to.atTime(23, 59, 59));
        }
        q.orderByAsc(ScenicEvent::getStartTime);
        return mapper.selectList(q);
    }

    @Override
    public List<ScenicEvent> adminList(Long scenicId) {
        LambdaQueryWrapper<ScenicEvent> q = new LambdaQueryWrapper<>();
        if (scenicId != null) {
            q.eq(ScenicEvent::getScenicId, scenicId);
        }
        q.orderByDesc(ScenicEvent::getStartTime);
        return mapper.selectList(q);
    }

    @Override
    public ScenicEvent create(EventSaveRequest req) {
        requireScenic(req.getScenicId());
        ScenicEvent e = new ScenicEvent();
        BeanUtils.copyProperties(req, e);
        e.setStartTime(parseTime(req.getStartTime(), "开始时间"));
        e.setEndTime(parseTime(req.getEndTime(), "结束时间"));
        if (e.getEndTime().isBefore(e.getStartTime())) {
            throw new BizException(ERR_BAD_PARAM, "结束时间不能早于开始时间");
        }
        e.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        e.setDeleted(0);
        mapper.insert(e);
        return mapper.selectById(e.getId());
    }

    @Override
    public ScenicEvent update(Long id, EventSaveRequest req) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "活动不存在");
        }
        requireScenic(req.getScenicId());
        ScenicEvent e = new ScenicEvent();
        BeanUtils.copyProperties(req, e);
        e.setId(id);
        e.setStartTime(parseTime(req.getStartTime(), "开始时间"));
        e.setEndTime(parseTime(req.getEndTime(), "结束时间"));
        if (e.getEndTime().isBefore(e.getStartTime())) {
            throw new BizException(ERR_BAD_PARAM, "结束时间不能早于开始时间");
        }
        mapper.updateById(e);
        return mapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "活动不存在");
        }
        mapper.deleteById(id);
    }

    private void requireScenic(Long scenicId) {
        Scenic s = scenicMapper.selectById(scenicId);
        if (s == null) {
            throw new BizException(ERR_BAD_PARAM, "所属景区不存在");
        }
    }

    private static LocalDateTime parseTime(String s, String label) {
        if (s == null || s.isBlank()) {
            throw new BizException(ERR_BAD_PARAM, label + "不能为空");
        }
        String t = s.trim().replace('T', ' ');
        if (t.length() == 10) {
            t = t + " 00:00:00";
        }
        try {
            return LocalDateTime.parse(t, FMT);
        } catch (Exception e) {
            throw new BizException(ERR_BAD_PARAM, label + "格式应为 yyyy-MM-dd HH:mm:ss（或 yyyy-MM-dd）");
        }
    }
}
