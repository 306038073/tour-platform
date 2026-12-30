package com.tourism.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 核销票码请求。 */
@Data
public class VerifyRequest {
    @NotBlank(message = "票码不能为空")
    private String code;
}
