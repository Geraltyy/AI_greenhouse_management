package com.SmartAG.service.impl;

import com.SmartAG.constant.JwtClaimsConstant;
import com.SmartAG.context.UserContext;
import com.SmartAG.dto.UserLoginDto;
import com.SmartAG.dto.UserQueryDto;
import com.SmartAG.dto.UserRegisterDto;
import com.SmartAG.dto.UserUpdateDto;
import com.SmartAG.entity.User;
import com.SmartAG.mapper.UserMapper;
import com.SmartAG.result.Result;
import com.SmartAG.service.UserService;
import com.SmartAG.utils.JwtUtil;
import com.SmartAG.vo.PageResultVO;
import com.SmartAG.vo.UserLoginVO;
import com.SmartAG.vo.UserVO;
import com.SmartAG.properties.JwtProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class UserServiceImpl implements UserService {

    @Autowired
    private JwtProperties jwtProperties;
    @Autowired
    private UserMapper userMapper;

    @Override
    public Result<UserLoginVO> login(UserLoginDto userLoginDto) {
        User user = userMapper.selectByIdAndPassword(userLoginDto.getUserId(),userLoginDto.getPassword());
        if(user != null) {
            Map<String, Object> claims=new HashMap<>();
            claims.put(JwtClaimsConstant.USER_ID,user.getUserId());
            claims.put(JwtClaimsConstant.USER_NAME,user.getUserName());
            claims.put(JwtClaimsConstant.USER_LEVEL, user.getUserLevel());

            //生成JWT令牌
            String jwt = JwtUtil.createJWT(jwtProperties.getSecretKey(), jwtProperties.getTtl(), claims);

            UserLoginVO userLoginVO = UserLoginVO.builder()
                    .userId(user.getUserId())
                    .userName(user.getUserName())
                    .userLevel(user.getUserLevel())
                    .token(jwt)
                    .build();

            return Result.success(userLoginVO);
        }else {
            return Result.error("登陆失败！");
        }
    }

    @Override
    public Result<String> register(UserRegisterDto userRegisterDto) {
        return registerUser(userRegisterDto);
    }

    @Override
    public Result<PageResultVO<UserVO>> pageQuery(UserQueryDto userQueryDto) {
        // 权限校验
        if (!checkSuperAdminPermission()) {
            return Result.error("当前用户无权限操作");
        }

        // 参数处理
        int page = userQueryDto.getPage() != null ? userQueryDto.getPage() : 1;
        int pageSize = userQueryDto.getPageSize() != null ? userQueryDto.getPageSize() : 10;
        int offset = (page - 1) * pageSize;

        // 构建查询条件
        User queryUser = User.builder()
                .userId(userQueryDto.getUserId())
                .userName(userQueryDto.getUserName())
                .userLevel(userQueryDto.getUserLevel())
                .build();

        // 查询数据
        Long total = userMapper.countByCondition(queryUser);
        List<User> userList = userMapper.selectByCondition(queryUser, offset, pageSize);

        // 转换为VO
        List<UserVO> userVOList = userList.stream()
                .map(user -> UserVO.builder()
                        .userId(user.getUserId())
                        .userName(user.getUserName())
                        .userLevel(user.getUserLevel())
                        .build())
                .collect(Collectors.toList());

        // 构建分页结果
        PageResultVO<UserVO> pageResult = PageResultVO.<UserVO>builder()
                .total(total)
                .records(userVOList)
                .page(page)
                .pageSize(pageSize)
                .build();

        return Result.success(pageResult);
    }

    @Override
    public Result<String> update(UserUpdateDto userUpdateDto) {
        // 权限校验
        if (!checkSuperAdminPermission()) {
            return Result.error("当前用户无权限操作");
        }

        // 参数校验
        if (!StringUtils.hasText(userUpdateDto.getUserId())) {
            return Result.error("用户ID不能为空");
        }

        try {
            // 检查用户是否存在
            if (!userMapper.existsByUserId(userUpdateDto.getUserId())) {
                return Result.error("用户不存在");
            }

            // 构建更新对象
            User user = User.builder()
                    .userId(userUpdateDto.getUserId())
                    .userName(userUpdateDto.getUserName())
                    .userPassword(userUpdateDto.getUserPassword())
                    .userLevel(userUpdateDto.getUserLevel())
                    .build();

            // 执行更新
            int result = userMapper.update(user);
            if (result > 0) {
                log.info("用户信息更新成功: operator={}, targetUser={}",
                        UserContext.getUserId(), userUpdateDto.getUserId());
                return Result.success("用户信息更新成功");
            } else {
                return Result.error("用户信息更新失败");
            }
        } catch (Exception e) {
            log.error("更新用户信息异常: {}", e.getMessage(), e);
            return Result.error("更新用户信息异常: " + e.getMessage());
        }
    }

    @Override
    public Result<List<UserVO>> listAll() {
        try {
            List<UserVO> userList = userMapper.selectAll();
            return Result.success(userList);
        } catch (Exception e) {
            log.error("获取用户列表异常", e);
            return Result.error("获取用户列表失败");
        }
    }

    /**
     * 检查当前用户是否为超级管理员
     */
    private boolean checkSuperAdminPermission() {
        if (UserContext.getUserLevel() == null) {
            Integer userLevel = userMapper.selectLevelById(UserContext.getUserId());
            UserContext.setUserLevel(userLevel);
        }
        if (UserContext.getUserLevel() != 1) {
            log.warn("用户无权限操作: currentUserId={}, currentLevel={}",
                    UserContext.getUserId(), UserContext.getUserLevel());
            return false;
        }
        return true;
    }

    @Override
    public Result<String> delete(String userId) {
        // 权限校验
        if (!checkSuperAdminPermission()) {
            return Result.error("当前用户无权限操作");
        }

        if (!StringUtils.hasText(userId)) {
            return Result.error("用户ID不能为空");
        }

        try {
            // 不能删除自己
            if (userId.equals(UserContext.getUserId())) {
                return Result.error("不能删除自己");
            }

            int result = userMapper.deleteById(userId);
            if (result > 0) {
                log.info("删除用户成功: operator={}, targetUser={}", UserContext.getUserId(), userId);
                return Result.success("删除成功");
            } else {
                return Result.error("删除失败，用户不存在");
            }
        } catch (Exception e) {
            log.error("删除用户异常", e);
            return Result.error("删除异常: " + e.getMessage());
        }
    }

    /**
     * 用户注册通用方法
     */
    private Result<String> registerUser(UserRegisterDto userRegisterDto) {
        if (!checkSuperAdminPermission()) {
            return Result.error("当前用户无权限操作");
        }

        // 检查要注册的用户ID是否已存在
        if (userMapper.existsByUserId(userRegisterDto.getUserId())) {
            return Result.error("用户ID已存在");
        }

        try {
            User user = User.builder()
                    .userId(userRegisterDto.getUserId())
                    .userName(userRegisterDto.getUserName())
                    .userPassword(userRegisterDto.getUserPassword())
                    .userLevel(userRegisterDto.getUserLevel())
                    .build();
            userMapper.insert(user);
            log.info("用户注册成功: operator={}, newUser={}",
                    UserContext.getUserId(), userRegisterDto.getUserId());
            return Result.success("用户注册成功");
        } catch (Exception e) {
            log.error("用户注册异常: {}", e.getMessage(), e);
            return Result.error("用户注册异常: " + e.getMessage());
        }
    }
}