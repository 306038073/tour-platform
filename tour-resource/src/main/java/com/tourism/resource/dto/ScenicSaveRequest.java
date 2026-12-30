package com.tourism.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/** 新增/修改景区请求（管理端）。 */
@Data
public class ScenicSaveRequest {
    @NotBlank(message = "景区名称不能为空")
    @Size(max = 80, message = "景区名称最多 80 字")
    private String name;
    private String city;
    private String district;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String level;
    private String intro;
    private String openTime;
    private String phone;
    private String coverUrl;
    private String images;
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
}
