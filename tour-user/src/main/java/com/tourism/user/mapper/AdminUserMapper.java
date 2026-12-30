package com.tourism.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tourism.user.entity.AdminUser;
import org.apache.ibatis.annotations.Mapper;

/** 管理员账号 Mapper（表名写死为 tour_admin.t_admin_user，跨库访问）。 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUser> {
}
