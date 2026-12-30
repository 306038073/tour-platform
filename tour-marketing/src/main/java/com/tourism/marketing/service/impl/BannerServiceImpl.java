package com.tourism.marketing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.marketing.dto.BannerSaveRequest;
import com.tourism.marketing.entity.ActivityBanner;
import com.tourism.marketing.mapper.ActivityBannerMapper;
import com.tourism.marketing.service.BannerService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 活动位实现。 */
@Service
public class BannerServiceImpl implements BannerService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final ActivityBannerMapper mapper;

    public BannerServiceImpl(ActivityBannerMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<ActivityBanner> publicList(String position) {
        LocalDateTime now = LocalDateTime.now();
        String pos = position == null || position.isBlank() ? "HOME" : position.trim().toUpperCase();
        return mapper.selectList(new LambdaQueryWrapper<ActivityBanner>()
                .eq(ActivityBanner::getStatus, 1).eq(ActivityBanner::getPosition, pos)
                .and(w -> w.isNull(ActivityBanner::getStartTime).or().le(ActivityBanner::getStartTime, now))
                .and(w -> w.isNull(ActivityBanner::getEndTime).or().ge(ActivityBanner::getEndTime, now))
                .orderByDesc(ActivityBanner::getSort).orderByDesc(ActivityBanner::getId));
    }

    @Override
    public List<ActivityBanner> adminList() {
        return mapper.selectList(new LambdaQueryWrapper<ActivityBanner>().orderByDesc(ActivityBanner::getSort).orderByDesc(ActivityBanner::getId));
    }

    @Override
    public ActivityBanner save(BannerSaveRequest req) {
        ActivityBanner b = new ActivityBanner();
        b.setTitle(req.getTitle().trim());
        b.setSubtitle(req.getSubtitle());
        b.setImageUrl(req.getImageUrl());
        b.setLinkUrl(req.getLinkUrl());
        b.setPosition(req.getPosition() == null || req.getPosition().isBlank() ? "HOME" : req.getPosition().trim().toUpperCase());
        b.setSort(req.getSort() == null ? 0 : req.getSort());
        b.setStartTime(parse(req.getStartTime()));
        b.setEndTime(parse(req.getEndTime()));
        b.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() != null) {
            ActivityBanner old = mapper.selectById(req.getId());
            if (old == null) throw new BizException(404, "活动位不存在");
            b.setId(old.getId());
            mapper.updateById(b);
            return mapper.selectById(b.getId());
        }
        mapper.insert(b);
        return mapper.selectById(b.getId());
    }

    @Override
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    private static LocalDateTime parse(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDateTime.parse(s.trim(), DT);
        } catch (Exception e) {
            throw new BizException(400, "时间格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}
