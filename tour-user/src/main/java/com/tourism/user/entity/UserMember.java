package com.tourism.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户会员信息（tour_user.t_user_member）：等级 + 积分余额。
 */
@Data
@TableName("t_user_member")
public class UserMember {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 1普通 2银卡 3金卡 4黑金 */
    private Integer level;

    /** 当前积分余额 */
    private Integer points;

    /** 累计获得积分 */
    private Integer totalPoints;

    /** 成长值 */
    private Integer growthValue;

    private LocalDateTime expireTime;

    private String extJson;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;

    /** 等级的中文名，给前端展示用 */
    public static String levelName(Integer level) {
        if (level == null) {
            return "普通会员";
        }
        return switch (level) {
            case 2 -> "银卡会员";
            case 3 -> "金卡会员";
            case 4 -> "黑金会员";
            default -> "普通会员";
        };
    }
}
