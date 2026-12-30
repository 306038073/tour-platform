package com.tourism.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.content.dto.ComplaintSaveRequest;
import com.tourism.content.entity.Complaint;
import com.tourism.content.mapper.ComplaintMapper;
import com.tourism.content.service.ComplaintService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 投诉实现。 */
@Service
public class ComplaintServiceImpl implements ComplaintService {

    private final ComplaintMapper mapper;

    public ComplaintServiceImpl(ComplaintMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Complaint submit(Long userId, ComplaintSaveRequest req) {
        String cat = req.getCategory() == null ? "OTHER" : req.getCategory().trim().toUpperCase();
        if (!List.of("TICKET", "SERVICE", "REFUND", "HYGIENE", "OTHER").contains(cat)) {
            throw new BizException(400, "投诉类别只支持 TICKET/SERVICE/REFUND/HYGIENE/OTHER");
        }
        Complaint c = new Complaint();
        c.setUserId(userId);
        c.setOrderNo(req.getOrderNo());
        c.setScenicId(req.getScenicId());
        c.setCategory(cat);
        c.setTitle(req.getTitle().trim());
        c.setContent(req.getContent().trim());
        c.setImages(req.getImages());
        c.setContact(req.getContact());
        c.setStatus(0);
        mapper.insert(c);
        return label(mapper.selectById(c.getId()));
    }

    @Override
    public List<Complaint> my(Long userId) {
        return mapper.selectList(new LambdaQueryWrapper<Complaint>().eq(Complaint::getUserId, userId).orderByDesc(Complaint::getId)).stream().map(this::label).toList();
    }

    @Override
    public List<Complaint> adminList(Integer status) {
        return mapper.selectList(new LambdaQueryWrapper<Complaint>().eq(status != null, Complaint::getStatus, status).orderByDesc(Complaint::getId)).stream().map(this::label).toList();
    }

    @Override
    public Complaint reply(Long id, String operator, String reply, Integer status) {
        Complaint c = mapper.selectById(id);
        if (c == null) throw new BizException(404, "投诉不存在");
        c.setReply(reply);
        c.setReplyBy(operator);
        c.setReplyTime(LocalDateTime.now());
        c.setStatus(status == null ? 2 : status);
        mapper.updateById(c);
        return label(mapper.selectById(id));
    }

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        for (int s = 0; s <= 3; s++) {
            res.put("status" + s, mapper.selectCount(new LambdaQueryWrapper<Complaint>().eq(Complaint::getStatus, s)));
        }
        return res;
    }

    private Complaint label(Complaint c) {
        if (c == null) return null;
        c.setStatusLabel(switch (c.getStatus() == null ? 0 : c.getStatus()) {
            case 0 -> "待处理";
            case 1 -> "处理中";
            case 2 -> "已回复/已解决";
            case 3 -> "已关闭";
            default -> "未知";
        });
        return c;
    }
}
