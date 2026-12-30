package com.tourism.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.common.result.ResultCode;
import com.tourism.common.security.JwtProperties;
import com.tourism.common.security.JwtUtil;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.dto.LoginResponse;
import com.tourism.user.dto.ProfileUpdateRequest;
import com.tourism.user.dto.RegisterRequest;
import com.tourism.user.dto.UserInfoVO;
import com.tourism.user.entity.User;
import com.tourism.user.entity.UserMember;
import com.tourism.user.entity.UserProfile;
import com.tourism.user.mapper.UserMapper;
import com.tourism.user.mapper.UserMemberMapper;
import com.tourism.user.mapper.UserProfileMapper;
import com.tourism.user.service.UserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户核心服务实现：注册、登录、资料、会员信息。
 */
@Service
public class UserServiceImpl implements UserService {

    /** 用户域错误码段：1xxxx（ResultCode 约定见 ADR-003） */
    public static final int ERR_USER_EXISTS = 10001;
    public static final int ERR_BAD_CREDENTIALS = 10002;
    public static final int ERR_USER_DISABLED = 10003;
    public static final int ERR_USER_NOT_FOUND = 10004;
    public static final int ERR_PHONE_EXISTS = 10005;
    public static final int ERR_BAD_PARAM = 10006;

    private final UserMapper userMapper;
    private final UserProfileMapper profileMapper;
    private final UserMemberMapper memberMapper;
    private final JwtProperties jwtProperties;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserServiceImpl(UserMapper userMapper, UserProfileMapper profileMapper,
                           UserMemberMapper memberMapper, JwtProperties jwtProperties) {
        this.userMapper = userMapper;
        this.profileMapper = profileMapper;
        this.memberMapper = memberMapper;
        this.jwtProperties = jwtProperties;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse register(RegisterRequest req) {
        // 1) 查重：用户名
        Long sameName = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (sameName != null && sameName > 0) {
            throw new BizException(ERR_USER_EXISTS, "用户名已被注册");
        }
        // 手机号查重（可空，空串按没填处理）
        String phone = normalize(req.getPhone());
        if (phone != null) {
            Long samePhone = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
            if (samePhone != null && samePhone > 0) {
                throw new BizException(ERR_PHONE_EXISTS, "手机号已被注册");
            }
        }
        // 2) 写用户
        User u = new User();
        u.setUsername(req.getUsername().trim());
        u.setPhone(phone);
        u.setPassword(passwordEncoder.encode(req.getPassword()));
        u.setNickname(req.getNickname() != null && !req.getNickname().isBlank() ? req.getNickname().trim() : req.getUsername());
        u.setGender(0);
        u.setStatus(1);
        u.setDeleted(0);
        userMapper.insert(u);

        // 3) 初始化资料行 + 会员行（普通会员，0 积分）
        UserProfile p = new UserProfile();
        p.setUserId(u.getId());
        p.setDeleted(0);
        profileMapper.insert(p);

        UserMember m = new UserMember();
        m.setUserId(u.getId());
        m.setLevel(1);
        m.setPoints(0);
        m.setTotalPoints(0);
        m.setGrowthValue(0);
        m.setDeleted(0);
        memberMapper.insert(m);

        return buildLoginResponse(u);
    }

    @Override
    public LoginResponse login(LoginRequest req) {
        String account = req.getUsername() == null ? "" : req.getUsername().trim();
        // 支持用户名或手机号登录
        User u = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .and(w -> w.eq(User::getUsername, account).or().eq(User::getPhone, account))
                .last("LIMIT 1"));
        if (u == null || u.getPassword() == null || !passwordEncoder.matches(req.getPassword(), u.getPassword())) {
            // 不区分“用户不存在”和“密码错误”，避免账号枚举
            throw new BizException(ERR_BAD_CREDENTIALS, "账号或密码错误");
        }
        if (u.getStatus() != null && u.getStatus() == 0) {
            throw new BizException(ERR_USER_DISABLED, "账号已被禁用，请联系客服");
        }
        // 更新最近登录时间（不改动 update_time 以外的东西）
        User upd = new User();
        upd.setId(u.getId());
        upd.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(upd);
        return buildLoginResponse(u);
    }

    @Override
    public UserInfoVO me(Long userId) {
        User u = requireUser(userId);
        UserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        UserMember m = memberMapper.selectOne(new LambdaQueryWrapper<UserMember>().eq(UserMember::getUserId, userId));
        return toVO(u, p, m);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserInfoVO updateProfile(Long userId, ProfileUpdateRequest req) {
        User u = requireUser(userId);

        // 1) t_user 上的昵称/头像/性别
        if (req.getNickname() != null || req.getAvatar() != null || req.getGender() != null) {
            LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<User>().eq(User::getId, userId);
            boolean has = false;
            if (req.getNickname() != null) {
                uw.set(User::getNickname, req.getNickname());
                has = true;
            }
            if (req.getAvatar() != null) {
                uw.set(User::getAvatar, req.getAvatar());
                has = true;
            }
            if (req.getGender() != null) {
                if (req.getGender() < 0 || req.getGender() > 2) {
                    throw new BizException(ERR_BAD_PARAM, "性别取值 0未知/1男/2女");
                }
                uw.set(User::getGender, req.getGender());
                has = true;
            }
            if (has) {
                userMapper.update(null, uw);
            }
        }

        // 2) t_user_profile 上的资料/偏好
        UserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        if (p == null) {
            p = new UserProfile();
            p.setUserId(userId);
            p.setDeleted(0);
        }
        boolean changed = false;
        if (req.getRealName() != null) {
            p.setRealName(req.getRealName());
            changed = true;
        }
        if (req.getBirthday() != null) {
            if (req.getBirthday().isBlank()) {
                p.setBirthday(null);
            } else {
                try {
                    p.setBirthday(LocalDate.parse(req.getBirthday()));
                } catch (Exception e) {
                    throw new BizException(ERR_BAD_PARAM, "生日格式应为 yyyy-MM-dd");
                }
            }
            changed = true;
        }
        if (req.getCity() != null) {
            p.setCity(req.getCity());
            changed = true;
        }
        if (req.getTravelStyle() != null) {
            p.setTravelStyle(req.getTravelStyle());
            changed = true;
        }
        if (req.getTags() != null) {
            p.setTags(req.getTags());
            changed = true;
        }
        if (changed) {
            if (p.getId() == null) {
                profileMapper.insert(p);
            } else {
                profileMapper.updateById(p);
            }
        }
        return me(userId);
    }

    // -------------------- 内部工具 --------------------

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BizException(ResultCode.UNAUTHORIZED, "未登录");
        }
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BizException(ERR_USER_NOT_FOUND, "用户不存在");
        }
        return u;
    }

    private LoginResponse buildLoginResponse(User u) {
        String token = JwtUtil.issue(jwtProperties.getSecret(), jwtProperties.getIssuer(),
                u.getId(), JwtUtil.ROLE_USER, JwtUtil.TYPE_USER, jwtProperties.getExpireSeconds());
        return new LoginResponse(token, u.getId(), u.getUsername(), u.getNickname(), u.getAvatar());
    }

    private static UserInfoVO toVO(User u, UserProfile p, UserMember m) {
        UserInfoVO vo = new UserInfoVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setPhone(u.getPhone());
        vo.setNickname(u.getNickname());
        vo.setAvatar(u.getAvatar());
        vo.setGender(u.getGender());
        if (m != null) {
            vo.setMemberLevel(m.getLevel());
            vo.setMemberLevelName(UserMember.levelName(m.getLevel()));
            vo.setPoints(m.getPoints());
        }
        if (p != null) {
            vo.setRealName(p.getRealName());
            vo.setBirthday(p.getBirthday() == null ? null : p.getBirthday().toString());
            vo.setCity(p.getCity());
            vo.setTravelStyle(p.getTravelStyle());
            vo.setTags(p.getTags());
        }
        return vo;
    }

    private static String normalize(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return s.trim();
    }
}
