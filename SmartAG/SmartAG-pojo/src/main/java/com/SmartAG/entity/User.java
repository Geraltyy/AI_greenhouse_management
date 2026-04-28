package com.SmartAG.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor      // 无参构造，MyBatis需要
@AllArgsConstructor     // 全参构造
@Data
@Builder
public class User {
    private String userId;
    private String userName;
    private String userPassword;
    private Integer userLevel;//1:超级管理员2:管理员3:普通用户
}
