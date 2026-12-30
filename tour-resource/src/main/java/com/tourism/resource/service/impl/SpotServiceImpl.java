package com.tourism.resource.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.resource.dto.SpotSaveRequest;
import com.tourism.resource.entity.Scenic;
import com.tourism.resource.entity.ScenicSpot;
import com.tourism.resource.mapper.ScenicMapper;
import com.tourism.resource.mapper.ScenicSpotMapper;
import com.tourism.resource.service.SpotService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/** 景点服务实现。 */
@Service
public class SpotServiceImpl implements SpotService {

    public static final int ERR_NOT_FOUND = 20201;
    public static final int ERR_BAD_PARAM = 20202;

    private final ScenicSpotMapper mapper;
    private final ScenicMapper scenicMapper;

    public SpotServiceImpl(ScenicSpotMapper mapper, ScenicMapper scenicMapper) {
        this.mapper = mapper;
        this.scenicMapper = scenicMapper;
    }

    @Override
    public ScenicSpot detail(Long id) {
        ScenicSpot s = mapper.selectById(id);
        if (s == null) {
            throw new BizException(ERR_NOT_FOUND, "景点不存在");
        }
        return s;
    }

    @Override
    public List<ScenicSpot> publicList(Long scenicId) {
        return list(scenicId, true);
    }

    @Override
    public List<ScenicSpot> adminList(Long scenicId) {
        return list(scenicId, false);
    }

    private List<ScenicSpot> list(Long scenicId, boolean onlyOnline) {
        LambdaQueryWrapper<ScenicSpot> q = new LambdaQueryWrapper<>();
        if (scenicId != null) {
            q.eq(ScenicSpot::getScenicId, scenicId);
        }
        if (onlyOnline) {
            q.eq(ScenicSpot::getStatus, 1);
        }
        q.orderByDesc(ScenicSpot::getSort).orderByAsc(ScenicSpot::getId);
        return mapper.selectList(q);
    }

    @Override
    public ScenicSpot create(SpotSaveRequest req) {
        requireScenic(req.getScenicId());
        ScenicSpot s = new ScenicSpot();
        BeanUtils.copyProperties(req, s);
        s.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        s.setSort(req.getSort() == null ? 0 : req.getSort());
        if (req.getRating() == null) {
            s.setRating(new java.math.BigDecimal("5.0"));
        }
        s.setDeleted(0);
        mapper.insert(s);
        return mapper.selectById(s.getId());
    }

    @Override
    public ScenicSpot update(Long id, SpotSaveRequest req) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "景点不存在");
        }
        requireScenic(req.getScenicId());
        ScenicSpot s = new ScenicSpot();
        BeanUtils.copyProperties(req, s);
        s.setId(id);
        mapper.updateById(s);
        return mapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        if (mapper.selectById(id) == null) {
            throw new BizException(ERR_NOT_FOUND, "景点不存在");
        }
        mapper.deleteById(id);
    }

    private void requireScenic(Long scenicId) {
        Scenic s = scenicMapper.selectById(scenicId);
        if (s == null) {
            throw new BizException(ERR_BAD_PARAM, "所属景区不存在");
        }
    }
}
