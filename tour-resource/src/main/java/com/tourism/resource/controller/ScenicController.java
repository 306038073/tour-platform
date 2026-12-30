package com.tourism.resource.controller;

import com.tourism.common.result.R;
import com.tourism.resource.dto.ScenicSaveRequest;
import com.tourism.resource.dto.ScenicVO;
import com.tourism.resource.service.ScenicService;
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

/**
 * 景区接口。
 * 用户端（公开只读）：GET /api/v1/resource/scenic、/scenic/{id}
 * 管理端（ADMIN）：  /api/v1/resource/admin/scenic ...
 */
@RestController
@RequestMapping("/api/v1/resource")
public class ScenicController {

    private final ScenicService service;

    public ScenicController(ScenicService service) {
        this.service = service;
    }

    // ---------- 用户端 ----------
    @GetMapping("/scenic")
    public R<List<ScenicVO>> list(@RequestParam(required = false) String city,
                                  @RequestParam(required = false) String keyword) {
        return R.ok(service.publicList(city, keyword));
    }

    @GetMapping("/scenic/{id}")
    public R<ScenicVO> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    // ---------- 管理端 ----------
    @GetMapping("/admin/scenic")
    public R<List<ScenicVO>> adminList(@RequestParam(required = false) String city,
                                       @RequestParam(required = false) String keyword) {
        return R.ok(service.adminList(city, keyword));
    }

    @PostMapping("/admin/scenic")
    public R<ScenicVO> create(@Valid @RequestBody ScenicSaveRequest req) {
        return R.ok(service.create(req));
    }

    @PutMapping("/admin/scenic/{id}")
    public R<ScenicVO> update(@PathVariable Long id, @Valid @RequestBody ScenicSaveRequest req) {
        return R.ok(service.update(id, req));
    }

    @DeleteMapping("/admin/scenic/{id}")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }
}
