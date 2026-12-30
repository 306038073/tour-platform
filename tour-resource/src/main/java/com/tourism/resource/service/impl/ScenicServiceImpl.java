package com.tourism.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.resource.dto.ScenicSaveRequest;
import com.tourism.resource.dto.ScenicVO;
import com.tourism.resource.entity.Scenic;
import com.tourism.resource.entity.TicketType;
import com.tourism.resource.mapper.ScenicMapper;
import com.tourism.resource.mapper.TicketTypeMapper;
import com.tourism.resource.service.ScenicService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 景区服务实现。错误码段：2xxxx。 */
@Service
public class ScenicServiceImpl implements ScenicService {

    public static final int ERR_NOT_FOUND = 20001;
    public static final int ERR_BAD_PARAM = 20002;

    private final ScenicMapper mapper;
    private final TicketTypeMapper ticketTypeMapper;

    public ScenicServiceImpl(ScenicMapper mapper, TicketTypeMapper ticketTypeMapper) {
        this.mapper = mapper;
        this.ticketTypeMapper = ticketTypeMapper;
    }

    @Override
    public ScenicVO detail(Long id) {
        Scenic s = mapper.selectById(id);
        if (s == null) {
            throw new BizException(ERR_NOT_FOUND, "景区不存在");
        }
        return toVO(s, Map.of());
    }

    @Override
    public List<ScenicVO> publicList(String city, String keyword) {
        return list(city, keyword, true);
    }

    @Override
    public List<ScenicVO> adminList(String city, String keyword) {
        return list(city, keyword, false);
    }

    private List<ScenicVO> list(String city, String keyword, boolean onlyOnline) {
        LambdaQueryWrapper<Scenic> q = new LambdaQueryWrapper<>();
        if (onlyOnline) {
            q.eq(Scenic::getStatus, 1);
        }
        if (city != null && !city.isBlank()) {
            q.eq(Scenic::getCity, city.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            q.and(w -> w.like(Scenic::getName, k).or().like(Scenic::getIntro, k));
        }
        q.orderByDesc(Scenic::getSort).orderByAsc(Scenic::getId);
        List<Scenic> rows = mapper.selectList(q);
        // 批量查票种最低价
        Map<Long, BigDecimal> minPrice = new HashMap<>();
        if (!rows.isEmpty()) {
            List<Long> ids = new ArrayList<>();
            for (Scenic r : rows) {
                ids.add(r.getId());
            }
            List<TicketType> tts = ticketTypeMapper.selectList(new LambdaQueryWrapper<TicketType>()
                    .in(TicketType::getScenicId, ids).eq(TicketType::getStatus, 1));
            for (TicketType t : tts) {
                BigDecimal cur = minPrice.get(t.getScenicId());
                if (cur == null || t.getPrice().compareTo(cur) < 0) {
                    minPrice.put(t.getScenicId(), t.getPrice());
                }
            }
        }
        List<ScenicVO> out = new ArrayList<>();
        for (Scenic r : rows) {
            out.add(toVO(r, minPrice));
        }
        return out;
    }

    @Override
    public ScenicVO create(ScenicSaveRequest req) {
        Scenic s = new Scenic();
        BeanUtils.copyProperties(req, s);
        s.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        s.setSort(req.getSort() == null ? 0 : req.getSort());
        s.setRating(req.getRating() == null ? new BigDecimal("5.0") : req.getRating());
        s.setDeleted(0);
        mapper.insert(s);
        return toVO(s, Map.of());
    }

    @Override
    public ScenicVO update(Long id, ScenicSaveRequest req) {
        Scenic old = mapper.selectById(id);
        if (old == null) {
            throw new BizException(ERR_NOT_FOUND, "景区不存在");
        }
        Scenic s = new Scenic();
        BeanUtils.copyProperties(req, s);
        s.setId(id);
        mapper.updateById(s);
        return detail(id);
    }

    @Override
    public void delete(Long id) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "景区不存在");
        }
        mapper.deleteById(id);
    }

    private static ScenicVO toVO(Scenic s, Map<Long, BigDecimal> minPrice) {
        ScenicVO vo = new ScenicVO();
        BeanUtils.copyProperties(s, vo);
        vo.setMinPrice(minPrice.get(s.getId()));
        return vo;
    }
}
