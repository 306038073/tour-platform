package com.tourism.lodging.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 房态日历（t_room_calendar：房型+日期 → 当日库存与价格）。 */
@Data
@TableName("t_room_calendar")
public class RoomCalendar {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long roomTypeId;
    private LocalDate stayDate;
    private Integer total;
    private Integer sold;
    private BigDecimal price;
    private Integer version;
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
