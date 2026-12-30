package com.tourism.lodging.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 房态预扣请求（按入住日期区间逐天扣一间房；orderNo 幂等）。 */
@Data
public class RoomPreDeductRequest {
    @NotNull(message = "房型ID不能为空")
    private Long roomTypeId;
    @NotBlank(message = "入住日期不能为空")
    private String checkIn;
    @NotBlank(message = "离店日期不能为空")
    private String checkOut;
    @NotNull(message = "房间数不能为空")
    @Min(value = 1, message = "房间数至少为 1")
    private Integer rooms;
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
