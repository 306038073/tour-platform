package com.tourism.lodging.service;

import com.tourism.lodging.dto.HomestaySaveRequest;
import com.tourism.lodging.dto.RoomCalendarSetRequest;
import com.tourism.lodging.dto.RoomPreDeductRequest;
import com.tourism.lodging.dto.RoomPreDeductResult;
import com.tourism.lodging.dto.RoomTypeSaveRequest;
import com.tourism.lodging.entity.Homestay;
import com.tourism.lodging.entity.RoomCalendar;
import com.tourism.lodging.entity.RoomType;

import java.time.LocalDate;
import java.util.List;

/** 住宿服务：住宿/房型 CRUD + 房态日历 + 房态预扣/释放。 */
public interface LodgingService {

    // ---------- 住宿 ----------
    List<Homestay> publicList(String city, String keyword);

    List<Homestay> adminList(String city, String keyword);

    Homestay detail(Long id);

    Homestay create(HomestaySaveRequest req);

    Homestay update(Long id, HomestaySaveRequest req);

    void delete(Long id);

    // ---------- 房型 ----------
    List<RoomType> publicRooms(Long homestayId);

    List<RoomType> adminRooms(Long homestayId);

    RoomType roomDetail(Long id);

    RoomType createRoom(RoomTypeSaveRequest req);

    RoomType updateRoom(Long id, RoomTypeSaveRequest req);

    void deleteRoom(Long id);

    // ---------- 房态日历 ----------
    List<RoomCalendar> calendar(Long roomTypeId, LocalDate from, int days);

    List<RoomCalendar> setCalendar(RoomCalendarSetRequest req);

    // ---------- 预扣 / 释放（M3 下单调用） ----------
    RoomPreDeductResult preDeduct(RoomPreDeductRequest req);

    RoomPreDeductResult release(RoomPreDeductRequest req);
}
