package com.tourism.marketing.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 秒杀活动保存请求。 */
@Data
public class SeckillSaveRequest {
    private Long id;
    @NotBlank(message = "活动名称不能为空")
    private String name;
    @NotNull(message = "票种ID不能为空")
    private Long ticketTypeId;
    @NotNull(message = "秒杀价不能为空")
    private BigDecimal seckillPrice;
    @NotNull(message = "秒杀库存不能为空")
    @Min(value = 1, message = "秒杀库存至少 1")
    private Integer totalStock;
    private Integer perUser;
    @NotBlank(message = "开始时间不能为空")
    private String startTime;
    @NotBlank(message = "结束时间不能为空")
    private String endTime;
    private Integer status;
}
