package com.tourism.resource.controller;

import com.tourism.common.result.R;
import com.tourism.resource.dto.StockLockResult;
import com.tourism.resource.dto.StockPreDeductRequest;
import com.tourism.resource.dto.StockReleaseRequest;
import com.tourism.resource.dto.StockSetRequest;
import com.tourism.resource.dto.TicketTypeSaveRequest;
import com.tourism.resource.entity.TicketStock;
import com.tourism.resource.entity.TicketType;
import com.tourism.resource.service.TicketStockService;
import com.tourism.resource.service.TicketTypeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 票种 + 分时库存接口。
 *
 * 用户端只读：GET /ticket?scenicId=、/ticket/{id}、/stock?ticketTypeId=&from=&days=
 * 管理端：/admin/ticket...、/admin/stock（设置）、/admin/stock/pre-deduct、/admin/stock/release
 *   —— 预扣原本给 M3 订单服务调用（服务间 Feign），先放在 admin 路径下便于手工验收/联调。
 */
@RestController
@RequestMapping("/api/v1/resource")
public class TicketController {

    private final TicketTypeService ticketService;
    private final TicketStockService stockService;

    public TicketController(TicketTypeService ticketService, TicketStockService stockService) {
        this.ticketService = ticketService;
        this.stockService = stockService;
    }

    // ---------- 用户端 ----------
    @GetMapping("/ticket")
    public R<List<TicketType>> list(@RequestParam(required = false) Long scenicId) {
        return R.ok(ticketService.publicList(scenicId));
    }

    @GetMapping("/ticket/{id}")
    public R<TicketType> detail(@PathVariable Long id) {
        return R.ok(ticketService.detail(id));
    }

    /** 用户端查库存日历：某票种从 from 起 days 天内各时段剩余库存（total/sold） */
    @GetMapping("/stock")
    public R<List<TicketStock>> calendar(@RequestParam Long ticketTypeId,
                                         @RequestParam(required = false) String from,
                                         @RequestParam(defaultValue = "7") int days) {
        LocalDate f = (from == null || from.isBlank()) ? null : LocalDate.parse(from.trim());
        return R.ok(stockService.publicCalendar(ticketTypeId, f, Math.min(Math.max(days, 1), 60)));
    }

    // ---------- 管理端：票种 ----------
    @GetMapping("/admin/ticket")
    public R<List<TicketType>> adminList(@RequestParam(required = false) Long scenicId) {
        return R.ok(ticketService.adminList(scenicId));
    }

    @PostMapping("/admin/ticket")
    public R<TicketType> create(@Valid @RequestBody TicketTypeSaveRequest req) {
        return R.ok(ticketService.create(req));
    }

    @PutMapping("/admin/ticket/{id}")
    public R<TicketType> update(@PathVariable Long id, @Valid @RequestBody TicketTypeSaveRequest req) {
        return R.ok(ticketService.update(id, req));
    }

    @DeleteMapping("/admin/ticket/{id}")
    public R<Void> delete(@PathVariable Long id) {
        ticketService.delete(id);
        return R.ok();
    }

    // ---------- 管理端：库存 ----------
    @GetMapping("/admin/stock")
    public R<List<TicketStock>> adminStock(@RequestParam Long ticketTypeId,
                                           @RequestParam(required = false) String date) {
        LocalDate d = (date == null || date.isBlank()) ? null : LocalDate.parse(date.trim());
        return R.ok(stockService.listByTicket(ticketTypeId, d));
    }

    /** 设置某票种某天某时段库存（管理端）；同日期时段已存在则覆盖 total */
    @PostMapping("/admin/stock")
    public R<TicketStock> setStock(@Valid @RequestBody StockSetRequest req) {
        return R.ok(stockService.set(req));
    }

    /** 预扣库存（M3 下单前调用；幂等：同 orderNo 重复调用不重复扣） */
    @PostMapping("/admin/stock/pre-deduct")
    public R<StockLockResult> preDeduct(@Valid @RequestBody StockPreDeductRequest req) {
        return R.ok(stockService.preDeduct(req));
    }

    /** 释放预扣（超时未支付/取消订单；幂等） */
    @PostMapping("/admin/stock/release")
    public R<StockLockResult> release(@Valid @RequestBody StockReleaseRequest req) {
        return R.ok(stockService.release(req));
    }
}
