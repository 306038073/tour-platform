package com.tourism.resource.controller;

import com.tourism.common.result.R;
import com.tourism.resource.dto.SpotSaveRequest;
import com.tourism.resource.entity.ScenicSpot;
import com.tourism.resource.service.SpotService;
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

import java.util.List;

/** 景点接口（景点详情一站式：历史/看点/消费参考）。 */
@RestController
@RequestMapping("/api/v1/resource")
public class SpotController {

    private final SpotService service;

    public SpotController(SpotService service) {
        this.service = service;
    }

    // ---------- 用户端 ----------
    @GetMapping("/spot")
    public R<List<ScenicSpot>> list(@RequestParam(required = false) Long scenicId) {
        return R.ok(service.publicList(scenicId));
    }

    @GetMapping("/spot/{id}")
    public R<ScenicSpot> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    // ---------- 管理端 ----------
    @GetMapping("/admin/spot")
    public R<List<ScenicSpot>> adminList(@RequestParam(required = false) Long scenicId) {
        return R.ok(service.adminList(scenicId));
    }

    @PostMapping("/admin/spot")
    public R<ScenicSpot> create(@Valid @RequestBody SpotSaveRequest req) {
        return R.ok(service.create(req));
    }

    @PutMapping("/admin/spot/{id}")
    public R<ScenicSpot> update(@PathVariable Long id, @Valid @RequestBody SpotSaveRequest req) {
        return R.ok(service.update(id, req));
    }

    @DeleteMapping("/admin/spot/{id}")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }
}
