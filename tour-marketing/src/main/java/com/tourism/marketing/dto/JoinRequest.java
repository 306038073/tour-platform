package com.tourism.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 秒杀/拼团下单请求（拼团可带 teamId，无则开新团）。 */
@Data
public class JoinRequest {
    private Long teamId;
    @NotBlank(message = "游玩日期不能为空")
    private String useDate;
    private String slot;
    private String contactName;
    private String contactPhone;
}
