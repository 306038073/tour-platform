package com.tourism.content.dto;

import lombok.Data;

/** 内容统计。 */
@Data
public class ContentStats {
    private long notePending;
    private long noteApproved;
    private long noteRejected;
    private long reviewTotal;
    private long complaintPending;
    private long sensitiveWordCount;
}
