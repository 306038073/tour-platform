package com.tourism.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 景区预约排队（t_queue_ticket）。 */
@Data
@TableName("t_queue_ticket")
public class QueueTicket {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String queueNo;
    private Long scenicId;
    private Long spotId;
    private Long userId;
    /** 0 等待 1 已叫号 2 已过号 3 已取消 */
    private Integer status;
    private LocalDateTime callTime;
    private LocalDate dateKey;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;

    /** 非表字段：前方还有几组 */
    @TableField(exist = false)
    private Integer aheadCount;
    @TableField(exist = false)
    private String statusLabel;
    @TableField(exist = false)
    private String dateText;
}
