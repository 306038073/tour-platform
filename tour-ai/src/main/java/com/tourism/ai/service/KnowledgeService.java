package com.tourism.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.ai.entity.AiKnowledge;
import com.tourism.ai.mapper.AiKnowledgeMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/** 知识库：景点讲解词 / 攻略 / FAQ / 运营文案；给导游、问答、规划做"事实约束"。 */
@Service
public class KnowledgeService {

    private final AiKnowledgeMapper mapper;

    public KnowledgeService(AiKnowledgeMapper mapper) {
        this.mapper = mapper;
    }

    public List<AiKnowledge> list(String category, String keyword) {
        LambdaQueryWrapper<AiKnowledge> q = new LambdaQueryWrapper<>();
        q.eq(AiKnowledge::getEnabled, 1);
        if (category != null && !category.isBlank()) {
            q.eq(AiKnowledge::getCategory, category);
        }
        if (keyword != null && !keyword.isBlank()) {
            q.and(w -> w.like(AiKnowledge::getTitle, keyword).or().like(AiKnowledge::getContent, keyword).or().like(AiKnowledge::getTags, keyword));
        }
        q.orderByDesc(AiKnowledge::getId);
        return mapper.selectList(q);
    }

    public List<AiKnowledge> adminList(String category, String keyword) {
        LambdaQueryWrapper<AiKnowledge> q = new LambdaQueryWrapper<>();
        if (category != null && !category.isBlank()) {
            q.eq(AiKnowledge::getCategory, category);
        }
        if (keyword != null && !keyword.isBlank()) {
            q.and(w -> w.like(AiKnowledge::getTitle, keyword).or().like(AiKnowledge::getContent, keyword));
        }
        q.orderByDesc(AiKnowledge::getId);
        return mapper.selectList(q);
    }

    public AiKnowledge save(AiKnowledge k) {
        if (k.getId() == null) {
            mapper.insert(k);
        } else {
            mapper.updateById(k);
        }
        return mapper.selectById(k.getId());
    }

    public void delete(Long id) {
        mapper.deleteById(id);
    }

    /** 取某景点最相关的讲解词（用于语音导游/行程亮点）。 */
    public AiKnowledge forSpot(Long spotId, String name) {
        AiKnowledge byRef = null;
        if (spotId != null) {
            byRef = mapper.selectOne(new LambdaQueryWrapper<AiKnowledge>()
                    .eq(AiKnowledge::getCategory, "SPOT").eq(AiKnowledge::getRefId, spotId).eq(AiKnowledge::getEnabled, 1).last("LIMIT 1"));
        }
        if (byRef != null) {
            return byRef;
        }
        if (name != null && !name.isBlank()) {
            return mapper.selectOne(new LambdaQueryWrapper<AiKnowledge>()
                    .eq(AiKnowledge::getCategory, "SPOT").eq(AiKnowledge::getEnabled, 1).like(AiKnowledge::getTitle, name).last("LIMIT 1"));
        }
        return null;
    }
}
