package com.tourism.order.dto;

import com.tourism.order.entity.Order;
import com.tourism.order.entity.OrderItem;
import com.tourism.order.entity.TicketCode;
import lombok.Data;

import java.util.List;

/** 订单详情（带明细 + 电子票码）。 */
@Data
public class OrderDetailVO {
    private Order order;
    private List<OrderItem> items;
    private List<TicketCode> codes;
}
