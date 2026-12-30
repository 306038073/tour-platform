package com.tourism.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新资料/偏好：只传要改的字段（全部可空，空表示不改）。
 * 字段留空字符串表示清空该字段。
 */
@Data
public class ProfileUpdateRequest {

    @Size(max = 50)
    private String nickname;

    @Size(max = 255)
    private String avatar;

    private Integer gender;

    @Size(max = 50)
    private String realName;

    /** yyyy-MM-dd */
    private String birthday;

    @Size(max = 50)
    private String city;

    @Size(max = 50)
    private String travelStyle;

    /** JSON 数组字符串，如 ["历史","美食"] */
    private String tags;
}
