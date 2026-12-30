package com.tourism.lodging.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/** 新增/修改住宿请求（管理端）。 */
@Data
public class HomestaySaveRequest {
    @NotBlank(message = "名称不能为空")
    private String name;
    private String type;
    private Long merchantId;
    private String city;
    private String district;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String intro;
    private String facilities;
    private String coverUrl;
    private String images;
    private String phone;
    private String checkInTime;
    private String checkOutTime;
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
}
