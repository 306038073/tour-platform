package com.tourism.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 拼团团（t_groupbuy_team）。 */
@Data
@TableName("t_groupbuy_team")
public class GroupbuyTeam {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long groupbuyId;
    private Long leaderUserId;
    private Integer groupSize;
    private Integer joinedCount;
    private Integer status;
    private LocalDateTime expireTime;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;

    @TableField(exist = false)
    private String statusLabel;
    @TableField(exist = false)
    private List<GroupbuyMember> members;
}
