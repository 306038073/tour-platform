package com.tourism.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 拼团成员（t_groupbuy_member）。 */
@Data
@TableName("t_groupbuy_member")
public class GroupbuyMember {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long teamId;
    private Long userId;
    private String orderNo;
    private String role;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
