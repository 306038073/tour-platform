package com.tourism.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tourism.user.entity.UserMember;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMemberMapper extends BaseMapper<UserMember> {
}
