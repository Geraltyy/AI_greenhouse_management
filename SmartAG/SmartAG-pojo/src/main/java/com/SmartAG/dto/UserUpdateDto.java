package com.SmartAG.dto;

import lombok.Data;

@Data
public class UserUpdateDto {
    private String userId;
    private String userName;
    private String userPassword;
    private Integer userLevel;
}