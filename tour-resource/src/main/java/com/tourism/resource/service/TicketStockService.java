package com.tourism.resource.service;

import com.tourism.resource.dto.StockLockResult;
import com.tourism.resource.dto.StockPreDeductRequest;
import com.tourism.resource.dto.StockReleaseRequest;
import com.tourism.resource.dto.StockSetRequest;
import com.tourism.resource.entity.TicketStock;

import java.time.LocalDate;
import java.util.List;

/** 票种分时库存服务（管理端设库存/查库存 + 预扣/释放，M3 下单调用预扣）。 */
public interface TicketStockService {

    /** 管理端：设置某票种某天某时段库存（存在则覆盖 total，sold 保留） */
    TicketStock set(StockSetRequest req);

    /** 管理端：查某票种某天的库存列表（按时段） */
    List<TicketStock> listByTicket(Long ticketTypeId, LocalDate date);

    /** 用户端：查某票种某天剩余库存（按时段，days 天） */
    List<TicketStock> publicCalendar(Long ticketTypeId, LocalDate from, int days);

    /** 预扣（幂等：同 orderNo 重复调用不重复扣） */
    StockLockResult preDeduct(StockPreDeductRequest req);

    /** 释放预扣（幂等：同 orderNo 只释放一次） */
    StockLockResult release(StockReleaseRequest req);
}
