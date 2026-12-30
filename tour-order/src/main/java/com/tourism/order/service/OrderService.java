package com.tourism.order.service;

import com.tourism.order.dto.CreateOrderRequest;
import com.tourism.order.dto.OrderDetailVO;
import com.tourism.order.entity.Order;

import java.util.List;
import java.util.Map;

/** 订单核心服务。 */
public interface OrderService {

    /** 下单（预扣库存 + 生成订单/明细/票码，状态 PENDING） */
    OrderDetailVO create(Long userId, CreateOrderRequest req);

    /** 模拟支付（PENDING → PAID；幂等） */
    OrderDetailVO pay(Long userId, String orderNo, String channel);

    /** 取消订单（仅 PENDING；释放预扣库存；幂等） */
    OrderDetailVO cancel(Long userId, String orderNo);

    /** 超时未支付自动关闭（定时任务调用；内部走 cancel 同样释放库存） */
    int closeExpired();

    /** 订单详情（只能看自己的；管理员可看任何人） */
    OrderDetailVO detail(Long userId, boolean admin, String orderNo);

    /** 我的订单列表（分页；status 可选） */
    Map<String, Object> myOrders(Long userId, Integer status, int page, int size);

    /** 管理员：订单列表（可选按状态/类型/用户过滤） */
    Map<String, Object> adminOrders(Integer status, String orderType, Long userId, int page, int size);

    /** 管理员：强制关闭待支付订单 */
    OrderDetailVO adminClose(String orderNo);

    /** 管理员统计：各状态数量 + 今日成交额 */
    Map<String, Object> stats();

    /** 内部：以营销价下单并立即支付（秒杀/拼团用，不允许外部调用；返回订单摘要） */
    Map<String, Object> internalCreateAndPay(Long userId, CreateOrderRequest req);
}
