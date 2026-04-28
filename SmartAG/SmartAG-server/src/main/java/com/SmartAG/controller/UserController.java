package com.SmartAG.controller;


import com.SmartAG.dto.UserLoginDto;

import com.SmartAG.dto.UserQueryDto;
import com.SmartAG.dto.UserRegisterDto;
import com.SmartAG.dto.UserUpdateDto;
import com.SmartAG.result.Result;
import com.SmartAG.service.UserService;

import com.SmartAG.vo.PageResultVO;
import com.SmartAG.vo.UserLoginVO;
import com.SmartAG.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@Slf4j
@Tag(name="用户管理",description = "用户相关接口")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    @Operation(summary = "用户登录",description = "根据用户Id和密码登录系统")
    public Result<UserLoginVO> login(@RequestBody UserLoginDto userLoginDto) {
        log.info("用户登录：{}}",userLoginDto);
        return userService.login(userLoginDto);
    }

    @PostMapping("/Register")
    @Operation(summary = "用户注册", description = "管理员用户创建新用户")
    public Result<String> register(@RequestBody UserRegisterDto userRegisterDto) {
        log.info("用户注册：{}",userRegisterDto);
        return userService.register(userRegisterDto);
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询用户", description = "超级管理员分页查询用户列表")
    public Result<PageResultVO<UserVO>> pageQuery(@RequestBody UserQueryDto userQueryDto) {
        log.info("分页查询用户：{}", userQueryDto);
        return userService.pageQuery(userQueryDto);
    }

    @PutMapping("/update")
    @Operation(summary = "修改用户信息", description = "超级管理员修改用户信息")
    public Result<String> update(@RequestBody UserUpdateDto userUpdateDto) {
        log.info("修改用户信息：{}", userUpdateDto);
        return userService.update(userUpdateDto);
    }

    @GetMapping("/list")
    @Operation(summary = "获取所有用户列表", description = "用于下拉选择等场景")
    public Result<java.util.List<UserVO>> listAll() {
        return userService.listAll();
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除用户", description = "超级管理员删除用户")
    public Result<String> delete(@RequestParam String userId) {
        log.info("删除用户：{}", userId);
        return userService.delete(userId);
    }

}
