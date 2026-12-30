package com.tourism.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tourism.common.exception.BizException;
import com.tourism.common.result.ResultCode;
import com.tourism.common.security.JwtProperties;
import com.tourism.common.security.JwtUtil;
import com.tourism.user.dto.ChangePasswordRequest;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.dto.LoginResponse;
import com.tourism.user.dto.ProfileUpdateRequest;
import com.tourism.user.dto.RegisterRequest;
import com.tourism.user.dto.UserInfoVO;
import com.tourism.user.dto.WxLoginRequest;
import com.tourism.user.entity.User;
import com.tourism.user.entity.UserMember;
import com.tourism.user.entity.UserProfile;
import com.tourism.user.mapper.UserMapper;
import com.tourism.user.mapper.UserMemberMapper;
import com.tourism.user.mapper.UserProfileMapper;
import com.tourism.user.service.LoginFailGuard;
import com.tourism.user.service.TokenBlacklistService;
import com.tourism.user.service.UserService;
import com.tourism.user.wechat.WxCodeToOpenid;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户核心服务实现：注册、登录（账密/微信）、资料、会员信息、登出、改密。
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
    public static final int ERR_ACCOUNT_LOCKED = 10007;

    /** 旅游偏好标签白名单（M6 行程规划、首页推荐都会用这组值） */
    public static final List<String> ALLOWED_TAGS = List.of(
            "历史", "美食", "亲子", "夜游", "自然", "摄影", "研学", "休闲", "演出", "购物");
    /** 可选的旅行风格 */
    public static final List<String> ALLOWED_STYLES = List.of("悠闲", "紧凑", "深度游", "打卡");
    /** 标签最多几个 */
    private static final int MAX_TAGS = 5;

    private final UserMapper userMapper;
    private final UserProfileMapper profileMapper;
    private final UserMemberMapper memberMapper;
    private final JwtProperties jwtProperties;
    private final WxCodeToOpenid wxCodeToOpenid;
    private final LoginFailGuard loginFailGuard;
    private final TokenBlacklistService tokenBlacklistService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserServiceImpl(UserMapper userMapper, UserProfileMapper profileMapper,
                           UserMemberMapper memberMapper, JwtProperties jwtProperties,
                           WxCodeToOpenid wxCodeToOpenid, LoginFailGuard loginFailGuard,
                           TokenBlacklistService tokenBlacklistService) {
        this.userMapper = userMapper;
        this.profileMapper = profileMapper;
        this.memberMapper = memberMapper;
        this.jwtProperties = jwtProperties;
        this.wxCodeToOpenid = wxCodeToOpenid;
        this.loginFailGuard = loginFailGuard;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse register(RegisterRequest req) {
        // 1) 查重：用户名
        Long sameName = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername().trim()));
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
        initProfileAndMember(u.getId());
        return buildLoginResponse(u);
    }

    @Override
    public LoginResponse login(LoginRequest req) {
        String account = req.getUsername() == null ? "" : req.getUsername().trim();
        // 0) 是否被锁定（防爆破）
        if (loginFailGuard.isLocked(account)) {
            long remain = loginFailGuard.lockRemainingSeconds(account);
            throw new BizException(ERR_ACCOUNT_LOCKED,
                    "密码连续输错次数过多，请 " + Math.max(1, (remain + 59) / 60) + " 分钟后再试");
        }
        // 支持用户名或手机号登录
        User u = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .and(w -> w.eq(User::getUsername, account).or().eq(User::getPhone, account))
                .last("LIMIT 1"));
        if (u == null || u.getPassword() == null || !passwordEncoder.matches(req.getPassword(), u.getPassword())) {
            // 不区分“用户不存在”和“密码错误”，避免账号枚举；同时记失败次数
            boolean locked = loginFailGuard.recordFailure(account);
            if (locked) {
                throw new BizException(ERR_ACCOUNT_LOCKED, "密码连续输错次数过多，账号已临时锁定 15 分钟");
            }
            throw new BizException(ERR_BAD_CREDENTIALS, "账号或密码错误");
        }
        if (u.getStatus() != null && u.getStatus() == 0) {
            throw new BizException(ERR_USER_DISABLED, "账号已被禁用，请联系客服");
        }
        loginFailGuard.clear(account);
        touchLastLogin(u.getId());
        return buildLoginResponse(u);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse wxLogin(WxLoginRequest req) {
        String openid = wxCodeToOpenid.code2openid(req.getCode());
        User u = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getWxOpenid, openid).last("LIMIT 1"));
        if (u == null) {
            // 新用户：自动建账号（用户名用 wx_ + openid 前 12 位，保证不重复）
            u = new User();
            u.setUsername("wx_" + (openid.length() > 12 ? openid.substring(0, 12) : openid));
            u.setWxOpenid(openid);
            u.setNickname(req.getNickname() != null && !req.getNickname().isBlank() ? req.getNickname().trim() : "微信用户");
            u.setAvatar(req.getAvatar());
            u.setGender(0);
            u.setStatus(1);
            u.setDeleted(0);
            userMapper.insert(u);
            initProfileAndMember(u.getId());
        } else {
            if (u.getStatus() != null && u.getStatus() == 0) {
                throw new BizException(ERR_USER_DISABLED, "账号已被禁用，请联系客服");
            }
            // 更新昵称/头像（如果带了）
            LambdaUpdateWrapper<User> uw = new LambdaUpdateWrapper<User>().eq(User::getId, u.getId());
            boolean has = false;
            if (req.getNickname() != null && !req.getNickname().isBlank()) {
                uw.set(User::getNickname, req.getNickname().trim());
                has = true;
            }
            if (req.getAvatar() != null && !req.getAvatar().isBlank()) {
                uw.set(User::getAvatar, req.getAvatar());
                has = true;
            }
            if (has) {
                userMapper.update(null, uw);
                u = userMapper.selectById(u.getId());
            }
            touchLastLogin(u.getId());
        }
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
                if (req.getNickname().isBlank()) {
                    throw new BizException(ERR_BAD_PARAM, "昵称不能为空");
                }
                uw.set(User::getNickname, req.getNickname().trim());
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
            p.setRealName(req.getRealName().trim());
            changed = true;
        }
        if (req.getBirthday() != null) {
            if (req.getBirthday().isBlank()) {
                p.setBirthday(null);
            } else {
                try {
                    LocalDate d = LocalDate.parse(req.getBirthday());
                    if (d.isAfter(LocalDate.now())) {
                        throw new BizException(ERR_BAD_PARAM, "生日不能晚于今天");
                    }
                    p.setBirthday(d);
                } catch (BizException e) {
                    throw e;
                } catch (Exception e) {
                    throw new BizException(ERR_BAD_PARAM, "生日格式应为 yyyy-MM-dd");
                }
            }
            changed = true;
        }
        if (req.getCity() != null) {
            p.setCity(req.getCity().trim());
            changed = true;
        }
        if (req.getTravelStyle() != null) {
            String style = req.getTravelStyle().trim();
            if (!style.isEmpty() && !ALLOWED_STYLES.contains(style)) {
                throw new BizException(ERR_BAD_PARAM, "旅行风格可选：" + String.join("/", ALLOWED_STYLES));
            }
            p.setTravelStyle(style);
            changed = true;
        }
        if (req.getTags() != null) {
            p.setTags(normalizeTags(req.getTags()));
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

    @Override
    public void logout(String jti, long remainingSeconds) {
        tokenBlacklistService.blacklist(jti, remainingSeconds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest req, String jti, long remainingSeconds) {
        User u = requireUser(userId);
        if (u.getPassword() == null || !passwordEncoder.matches(req.getOldPassword(), u.getPassword())) {
            throw new BizException(ERR_BAD_CREDENTIALS, "原密码不正确");
        }
        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new BizException(ERR_BAD_PARAM, "新密码不能与原密码相同");
        }
        User upd = new User();
        upd.setId(userId);
        upd.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(upd);
        // 改密后当前 token 作废，要求重新登录
        tokenBlacklistService.blacklist(jti, remainingSeconds);
    }

    // -------------------- 内部工具 --------------------

    private void initProfileAndMember(Long userId) {
        UserProfile p = new UserProfile();
        p.setUserId(userId);
        p.setDeleted(0);
        profileMapper.insert(p);

        UserMember m = new UserMember();
        m.setUserId(userId);
        m.setLevel(1);
        m.setPoints(0);
        m.setTotalPoints(0);
        m.setGrowthValue(0);
        m.setDeleted(0);
        memberMapper.insert(m);
    }

    private void touchLastLogin(Long userId) {
        User upd = new User();
        upd.setId(userId);
        upd.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(upd);
    }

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

    /**
     * 标签校验 + 规范化：支持传 JSON 数组字符串（如 ["历史","美食"]），也支持用逗号直接分隔。
     * 去重、去空白；超出白名单或数量上限报参数错误。
     */
    private String normalizeTags(String raw) {
        String text = raw.trim();
        if (text.isEmpty() || "[]".equals(text)) {
            return "[]";
        }
        List<String> items = new ArrayList<>();
        if (text.startsWith("[")) {
            try {
                List<?> list = objectMapper.readValue(text, List.class);
                for (Object o : list) {
                    if (o != null) {
                        items.add(com.fasterxml.jackson.databind.node.TextNode.valueOf(o.toString()).asText().trim());
                    }
                }
            } catch (Exception e) {
                throw new BizException(ERR_BAD_PARAM, "tags 需为 JSON 字符串数组，例如 [\"历史\",\"美食\"]");
            }
        } else {
            for (String s : text.split("[,，]")) {
                items.add(s.trim());
            }
        }
        Set<String> out = new LinkedHashSet<>();
        for (String it : items) {
            if (it.isEmpty()) {
                continue;
            }
            if (!ALLOWED_TAGS.contains(it)) {
                throw new BizException(ERR_BAD_PARAM, "不支持的偏好标签：" + it + "（可选：" + String.join("/", ALLOWED_TAGS) + "）");
            }
            out.add(it);
        }
        if (out.size() > MAX_TAGS) {
            throw new BizException(ERR_BAD_PARAM, "最多选择 " + MAX_TAGS + " 个偏好标签");
        }
        try {
            return objectMapper.writeValueAsString(new ArrayList<>(out));
        } catch (Exception e) {
            throw new BizException(ERR_BAD_PARAM, "tags 处理失败");
        }
    }
}
