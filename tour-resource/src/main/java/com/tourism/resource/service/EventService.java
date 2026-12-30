package com.tourism.resource.service;

import com.tourism.resource.dto.EventSaveRequest;
import com.tourism.resource.entity.ScenicEvent;

import java.time.LocalDate;
import java.util.List;

/** 景点活动服务（活动日历）。 */
public interface EventService {
    ScenicEvent detail(Long id);

    /** 用户端：某景区（可空=全部）在 [from, to] 日期范围内的活动 */
    List<ScenicEvent> publicList(Long scenicId, LocalDate from, LocalDate to);

    List<ScenicEvent> adminList(Long scenicId);

    ScenicEvent create(EventSaveRequest req);

    ScenicEvent update(Long id, EventSaveRequest req);

    void delete(Long id);
}
