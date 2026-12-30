package com.tourism.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.resource.dto.TicketTypeSaveRequest;
import com.tourism.resource.entity.Scenic;
import com.tourism.resource.entity.TicketType;
import com.tourism.resource.mapper.ScenicMapper;
import com.tourism.resource.mapper.TicketTypeMapper;
import com.tourism.resource.service.TicketTypeService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/** 票种服务实现。 */
@Service
public class TicketTypeServiceImpl implements TicketTypeService {

    public static final int ERR_NOT_FOUND = 20101;
    public static final int ERR_BAD_PARAM = 20102;

    private final TicketTypeMapper mapper;
    private final ScenicMapper scenicMapper;

    public TicketTypeServiceImpl(TicketTypeMapper mapper, ScenicMapper scenicMapper) {
        this.mapper = mapper;
        this.scenicMapper = scenicMapper;
    }

    @Override
    public TicketType detail(Long id) {
        TicketType t = mapper.selectById(id);
        if (t == null) {
            throw new BizException(ERR_NOT_FOUND, "票种不存在");
        }
        return t;
    }

    @Override
    public List<TicketType> publicList(Long scenicId) {
        return list(scenicId, true);
    }

    @Override
    public List<TicketType> adminList(Long scenicId) {
        return list(scenicId, false);
    }

    private List<TicketType> list(Long scenicId, boolean onlyOnline) {
        LambdaQueryWrapper<TicketType> q = new LambdaQueryWrapper<>();
        if (scenicId != null) {
            q.eq(TicketType::getScenicId, scenicId);
        }
        if (onlyOnline) {
            q.eq(TicketType::getStatus, 1);
        }
        q.orderByDesc(TicketType::getSort).orderByAsc(TicketType::getId);
        return mapper.selectList(q);
    }

    @Override
    public TicketType create(TicketTypeSaveRequest req) {
        requireScenic(req.getScenicId());
        TicketType t = new TicketType();
        BeanUtils.copyProperties(req, t);
        t.setStockMode(req.getStockMode() == null ? 1 : req.getStockMode());
        t.setStockDaily(req.getStockDaily() == null ? 0 : req.getStockDaily());
        t.setMaxPerOrder(req.getMaxPerOrder() == null ? 5 : req.getMaxPerOrder());
        t.setValidDays(req.getValidDays() == null ? 1 : req.getValidDays());
        t.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        t.setSort(req.getSort() == null ? 0 : req.getSort());
        t.setSaleStart(parseTime(req.getSaleStart(), "开售时间"));
        t.setSaleEnd(parseTime(req.getSaleEnd(), "停售时间"));
        t.setDeleted(0);
        mapper.insert(t);
        return mapper.selectById(t.getId());
    }

    @Override
    public TicketType update(Long id, TicketTypeSaveRequest req) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "票种不存在");
        }
        requireScenic(req.getScenicId());
        TicketType t = new TicketType();
        BeanUtils.copyProperties(req, t);
        t.setId(id);
        t.setSaleStart(parseTime(req.getSaleStart(), "开售时间"));
        t.setSaleEnd(parseTime(req.getSaleEnd(), "停售时间"));
        mapper.updateById(t);
        return mapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "票种不存在");
        }
        mapper.deleteById(id);
    }

    private void requireScenic(Long scenicId) {
        Scenic s = scenicMapper.selectById(scenicId);
        if (s == null) {
            throw new BizException(ERR_BAD_PARAM, "所属景区不存在");
        }
    }

    static LocalDateTime parseTime(String s, String label) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String t = s.trim().replace('T', ' ');
        if (t.length() == 10) {
            t = t + " 00:00:00";
        }
        try {
            return LocalDateTime.parse(t, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (DateTimeParseException e) {
            throw new BizException(ERR_BAD_PARAM, label + "格式应为 yyyy-MM-dd HH:mm:ss（或 yyyy-MM-dd）");
        }
    }
}
