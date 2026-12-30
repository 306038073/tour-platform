package com.tourism.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tourism.content.entity.SensitiveWord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SensitiveWordMapper extends BaseMapper<SensitiveWord> {

    /** 物理删除某敏感词（用于清理软删残留，避免 uk_word 冲突） */
    @Delete("DELETE FROM t_sensitive_word WHERE word = #{word}")
    int physicalDeleteByWord(@Param("word") String word);
}
