package com.tourism.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tourism.content.entity.ContentLike;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ContentLikeMapper extends BaseMapper<ContentLike> {

    /** 物理删除某用户对某对象的点赞（不使用逻辑删除，避免唯一索引残留） */
    @Delete("DELETE FROM t_content_like WHERE target_type = #{targetType} AND target_id = #{targetId} AND user_id = #{userId}")
    int physicalDelete(@Param("targetType") String targetType, @Param("targetId") Long targetId, @Param("userId") Long userId);
}
