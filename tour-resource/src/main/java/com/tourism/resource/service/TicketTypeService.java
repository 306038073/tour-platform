package com.tourism.resource.service;

import com.tourism.resource.dto.TicketTypeSaveRequest;
import com.tourism.resource.entity.TicketType;

import java.util.List;

/** 票种服务。 */
public interface TicketTypeService {
    TicketType detail(Long id);

    List<TicketType> publicList(Long scenicId);

    List<TicketType> adminList(Long scenicId);

    TicketType create(TicketTypeSaveRequest req);

    TicketType update(Long id, TicketTypeSaveRequest req);

    void delete(Long id);
}
