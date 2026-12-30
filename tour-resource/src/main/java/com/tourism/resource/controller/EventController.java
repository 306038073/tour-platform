package com.tourism.resource.controller;

import com.tourism.common.result.R;
import com.tourism.resource.dto.EventSaveRequest;
import com.tourism.resource.entity.ScenicEvent;
import com.tourism.resource.service.EventService;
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

/** 景点活动接口（演唱会/烟花秀/节庆，活动日历）。 */
@RestController
@RequestMapping("/api/v1/resource")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    // ---------- 用户端 ----------
    /** 活动列表：scenicId 可空，from/to 为 yyyy-MM-dd（可空） */
    @GetMapping("/event")
    public R<List<ScenicEvent>> list(@RequestParam(required = false) Long scenicId,
                                     @RequestParam(required = false) String from,
                                     @RequestParam(required = false) String to) {
        return R.ok(service.publicList(scenicId, parseDate(from), parseDate(to)));
    }

    @GetMapping("/event/{id}")
    public R<ScenicEvent> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    // ---------- 管理端 ----------
    @GetMapping("/admin/event")
    public R<List<ScenicEvent>> adminList(@RequestParam(required = false) Long scenicId) {
        return R.ok(service.adminList(scenicId));
    }

    @PostMapping("/admin/event")
    public R<ScenicEvent> create(@Valid @RequestBody EventSaveRequest req) {
        return R.ok(service.create(req));
    }

    @PutMapping("/admin/event/{id}")
    public R<ScenicEvent> update(@PathVariable Long id, @Valid @RequestBody EventSaveRequest req) {
        return R.ok(service.update(id, req));
    }

    @DeleteMapping("/admin/event/{id}")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            throw new com.tourism.common.exception.BizException(20302, "日期格式应为 yyyy-MM-dd");
        }
    }
}
