package com.tourism.lodging.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 房型（t_room_type）。 */
@Data
@TableName("t_room_type")
public class RoomType {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long homestayId;
    private String name;
    private String bedType;
    private Integer area;
    private Integer maxGuests;
    private Integer hasBreakfast;
    private BigDecimal basePrice;
    private Integer totalRooms;
    private String images;
    private String intro;
    private Integer status;
    private Integer sort;
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
