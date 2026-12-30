package com.tourism.lodging.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 新增/修改房型请求（管理端）。 */
@Data
public class RoomTypeSaveRequest {
    @NotNull(message = "所属住宿不能为空")
    private Long homestayId;
    @NotBlank(message = "房型名称不能为空")
    private String name;
    private String bedType;
    private Integer area;
    private Integer maxGuests;
    private Integer hasBreakfast;
    @NotNull(message = "门市价不能为空")
    @Min(value = 0, message = "价格不能为负")
    private BigDecimal basePrice;
    @Min(value = 0, message = "房间数不能为负")
    private Integer totalRooms;
    private String images;
    private String intro;
    private Integer status;
    private Integer sort;
}
