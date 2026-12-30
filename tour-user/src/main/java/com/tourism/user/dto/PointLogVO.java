package com.tourism.user.dto;

import lombok.Data;

/** 积分流水展示对象。 */
@Data
public class PointLogVO {

    private Long id;
    private Integer changeValue;
    private Integer balanceAfter;
    private String reason;
    private String bizNo;
    private String remark;
    private String createTime;
}
