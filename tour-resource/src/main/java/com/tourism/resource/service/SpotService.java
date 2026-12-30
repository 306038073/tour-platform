package com.tourism.resource.service;

import com.tourism.resource.dto.SpotSaveRequest;
import com.tourism.resource.entity.ScenicSpot;

import java.util.List;

/** 景点服务。 */
public interface SpotService {
    ScenicSpot detail(Long id);

    List<ScenicSpot> publicList(Long scenicId);

    List<ScenicSpot> adminList(Long scenicId);

    ScenicSpot create(SpotSaveRequest req);

    ScenicSpot update(Long id, SpotSaveRequest req);

    void delete(Long id);
}
