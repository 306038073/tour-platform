package com.tourism.content.dto;

import lombok.Data;

/** 审核通过/驳回请求。 */
@Data
public class AuditRequest {
    /** 驳回/下线/隐藏原因 */
    private String reason;
}
