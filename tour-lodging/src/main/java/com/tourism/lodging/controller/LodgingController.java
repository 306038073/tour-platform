package com.tourism.lodging.controller;

import com.tourism.common.result.R;
import com.tourism.lodging.dto.HomestaySaveRequest;
import com.tourism.lodging.dto.RoomCalendarSetRequest;
import com.tourism.lodging.dto.RoomPreDeductRequest;
import com.tourism.lodging.dto.RoomPreDeductResult;
import com.tourism.lodging.dto.RoomTypeSaveRequest;
import com.tourism.lodging.entity.Homestay;
import com.tourism.lodging.entity.RoomCalendar;
import com.tourism.lodging.entity.RoomType;
import com.tourism.lodging.service.LodgingService;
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
 * 住宿接口。
 * 用户端公开只读：/homestay、/homestay/{id}、/room?homestayId=、/calendar?roomTypeId=&from=&days=
 * 管理端（ADMIN）：/admin/homestay...、/admin/room...、/admin/calendar、/admin/room/pre-deduct、/admin/room/release
 */
@RestController
@RequestMapping("/api/v1/lodging")
public class LodgingController {

    private final LodgingService service;

    public LodgingController(LodgingService service) {
        this.service = service;
    }

    // ---------- 用户端 ----------
    @GetMapping("/homestay")
    public R<List<Homestay>> list(@RequestParam(required = false) String city,
                                  @RequestParam(required = false) String keyword) {
        return R.ok(service.publicList(city, keyword));
    }

    @GetMapping("/homestay/{id}")
    public R<Homestay> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @GetMapping("/room")
    public R<List<RoomType>> rooms(@RequestParam(required = false) Long homestayId) {
        return R.ok(service.publicRooms(homestayId));
    }

    @GetMapping("/room/{id}")
    public R<RoomType> roomDetail(@PathVariable Long id) {
        return R.ok(service.roomDetail(id));
    }

    /** 房态日历：某房型从 from 起 days 天内每天的 total/sold/price */
    @GetMapping("/calendar")
    public R<List<RoomCalendar>> calendar(@RequestParam Long roomTypeId,
                                          @RequestParam(required = false) String from,
                                          @RequestParam(defaultValue = "14") int days) {
        LocalDate f = (from == null || from.isBlank()) ? null : LocalDate.parse(from.trim());
        return R.ok(service.calendar(roomTypeId, f, Math.min(Math.max(days, 1), 60)));
    }

    // ---------- 管理端：住宿 ----------
    @GetMapping("/admin/homestay")
    public R<List<Homestay>> adminList(@RequestParam(required = false) String city,
                                       @RequestParam(required = false) String keyword) {
        return R.ok(service.adminList(city, keyword));
    }

    @PostMapping("/admin/homestay")
    public R<Homestay> create(@Valid @RequestBody HomestaySaveRequest req) {
        return R.ok(service.create(req));
    }

    @PutMapping("/admin/homestay/{id}")
    public R<Homestay> update(@PathVariable Long id, @Valid @RequestBody HomestaySaveRequest req) {
        return R.ok(service.update(id, req));
    }

    @DeleteMapping("/admin/homestay/{id}")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    // ---------- 管理端：房型 ----------
    @GetMapping("/admin/room")
    public R<List<RoomType>> adminRooms(@RequestParam(required = false) Long homestayId) {
        return R.ok(service.adminRooms(homestayId));
    }

    @PostMapping("/admin/room")
    public R<RoomType> createRoom(@Valid @RequestBody RoomTypeSaveRequest req) {
        return R.ok(service.createRoom(req));
    }

    @PutMapping("/admin/room/{id}")
    public R<RoomType> updateRoom(@PathVariable Long id, @Valid @RequestBody RoomTypeSaveRequest req) {
        return R.ok(service.updateRoom(id, req));
    }

    @DeleteMapping("/admin/room/{id}")
    public R<Void> deleteRoom(@PathVariable Long id) {
        service.deleteRoom(id);
        return R.ok();
    }

    // ---------- 管理端：房态日历 ----------
    @GetMapping("/admin/calendar")
    public R<List<RoomCalendar>> adminCalendar(@RequestParam Long roomTypeId,
                                               @RequestParam(required = false) String from,
                                               @RequestParam(defaultValue = "14") int days) {
        LocalDate f = (from == null || from.isBlank()) ? null : LocalDate.parse(from.trim());
        return R.ok(service.calendar(roomTypeId, f, Math.min(Math.max(days, 1), 60)));
    }

    /** 批量设置房态/调价（开始~结束日期，含首尾） */
    @PostMapping("/admin/calendar")
    public R<List<RoomCalendar>> setCalendar(@Valid @RequestBody RoomCalendarSetRequest req) {
        return R.ok(service.setCalendar(req));
    }

    /** 房态预扣（M3 下单前调用；按晚逐日扣，幂等） */
    @PostMapping("/admin/room/pre-deduct")
    public R<RoomPreDeductResult> preDeduct(@Valid @RequestBody RoomPreDeductRequest req) {
        return R.ok(service.preDeduct(req));
    }

    /** 释放预扣（超时未支付/取消订单；幂等） */
    @PostMapping("/admin/room/release")
    public R<RoomPreDeductResult> release(@Valid @RequestBody RoomPreDeductRequest req) {
        return R.ok(service.release(req));
    }
}
