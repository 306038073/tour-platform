package com.tourism.marketing.service;

import com.tourism.marketing.dto.BannerSaveRequest;
import com.tourism.marketing.entity.ActivityBanner;

import java.util.List;

/** 活动位/运营内容服务（首页可配置卡片）。 */
public interface BannerService {
    List<ActivityBanner> publicList(String position);

    List<ActivityBanner> adminList();

    ActivityBanner save(BannerSaveRequest req);

    void delete(Long id);
}
