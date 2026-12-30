package com.tourism.content.service;

import com.tourism.content.dto.ComplaintSaveRequest;
import com.tourism.content.entity.Complaint;

import java.util.List;
import java.util.Map;

/** 投诉客服服务。 */
public interface ComplaintService {

    Complaint submit(Long userId, ComplaintSaveRequest req);

    List<Complaint> my(Long userId);

    List<Complaint> adminList(Integer status);

    Complaint reply(Long id, String operator, String reply, Integer status);

    Map<String, Object> stats();
}
