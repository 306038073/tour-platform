package com.tourism.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 积分流水（tour_user.t_point_log）：每次积分变动记一条，可追溯。
 */
@Data
@TableName("t_point_log")
public class PointLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 变动值（正=加，负=减） */
    private Integer changeValue;

    /** 变动后余额 */
    private Integer balanceAfter;

    /** 原因：ORDER_CONSUME / REVIEW / EXCHANGE / ADMIN */
    private String reason;

    /** 关联业务单号（订单号等） */
    private String bizNo;

    private String remark;

    private String extJson;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
