package com.tourism.content.service;

import java.util.List;

/** 敏感词服务：检测（命中拦截级词则拒绝发布；命中提示级词则返回提示）。 */
public interface SensitiveWordService {

    /** 命中结果：blocked=命中 level1，warn=命中 level2 词列表 */
    CheckResult check(String text);

    List<String> allWords();

    void add(String word, Integer level);

    void remove(Long id);

    class CheckResult {
        public boolean blocked;
        public String blockedWord;
        public List<String> warnWords;
    }
}
