package com.tourism.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.content.entity.SensitiveWord;
import com.tourism.content.mapper.SensitiveWordMapper;
import com.tourism.content.service.SensitiveWordService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** 敏感词实现：全量加载（词库很小）后做 includes 匹配；level1 直接拦截，level2 给出提示。 */
@Service
public class SensitiveWordServiceImpl implements SensitiveWordService {

    private final SensitiveWordMapper mapper;

    public SensitiveWordServiceImpl(SensitiveWordMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public CheckResult check(String text) {
        CheckResult r = new CheckResult();
        r.warnWords = new ArrayList<>();
        if (text == null || text.isBlank()) return r;
        List<SensitiveWord> words = mapper.selectList(new LambdaQueryWrapper<SensitiveWord>().eq(SensitiveWord::getEnabled, 1));
        String lower = text.toLowerCase();
        for (SensitiveWord w : words) {
            if (w.getWord() == null || w.getWord().isBlank()) continue;
            if (lower.contains(w.getWord().toLowerCase())) {
                if (w.getLevel() != null && w.getLevel() == 1) {
                    r.blocked = true;
                    r.blockedWord = w.getWord();
                    return r;
                }
                r.warnWords.add(w.getWord());
            }
        }
        return r;
    }

    @Override
    public List<String> allWords() {
        List<SensitiveWord> list = mapper.selectList(new LambdaQueryWrapper<SensitiveWord>().orderByAsc(SensitiveWord::getId));
        List<String> out = new ArrayList<>();
        for (SensitiveWord w : list) {
            out.add(w.getWord() + (w.getLevel() != null && w.getLevel() == 1 ? "" : "(提示)"));
        }
        return out;
    }

    @Override
    public void add(String word, Integer level) {
        if (word == null || word.isBlank()) throw new BizException(400, "敏感词不能为空");
        String w = word.trim();
        // 先清掉软删的同名残留，避免唯一索引 uk_word 冲突
        mapper.physicalDeleteByWord(w);
        Long exists = mapper.selectCount(new LambdaQueryWrapper<SensitiveWord>().eq(SensitiveWord::getWord, w));
        if (exists != null && exists > 0) throw new BizException(400, "敏感词已存在: " + w);
        SensitiveWord sw = new SensitiveWord();
        sw.setWord(w);
        sw.setLevel(level == null ? 1 : (level == 2 ? 2 : 1));
        sw.setEnabled(1);
        mapper.insert(sw);
    }

    @Override
    public void remove(Long id) {
        mapper.deleteById(id);
    }
}
