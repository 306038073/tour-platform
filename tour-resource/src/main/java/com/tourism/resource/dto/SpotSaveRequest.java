package com.tourism.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 新增/修改景点请求（管理端）。 */
@Data
public class SpotSaveRequest {
    @NotNull(message = "所属景区不能为空")
    private Long scenicId;
    @NotBlank(message = "景点名称不能为空")
    private String name;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String coverUrl;
    private String images;
    private String history;
    private String highlights;
    private String costRef;
    private String openTime;
    private String phone;
    private Integer durationMin;
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
}
