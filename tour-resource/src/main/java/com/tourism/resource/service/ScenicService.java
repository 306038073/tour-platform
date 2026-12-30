package com.tourism.resource.service;

import com.tourism.resource.dto.ScenicSaveRequest;
import com.tourism.resource.dto.ScenicVO;

import java.util.List;

/** 景区服务（管理端增删改 + 用户端查询）。 */
public interface ScenicService {
    ScenicVO detail(Long id);

    /** 用户端：上架景区列表（可按城市/关键字筛选） */
    List<ScenicVO> publicList(String city, String keyword);

    /** 管理端：全部景区（含下架） */
    List<ScenicVO> adminList(String city, String keyword);

    ScenicVO create(ScenicSaveRequest req);

    ScenicVO update(Long id, ScenicSaveRequest req);

    void delete(Long id);
}
