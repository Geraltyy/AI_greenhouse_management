// UserQueryDto.java
package com.SmartAG.dto;

import lombok.Data;

@Data
public class UserQueryDto {
    private String userId;
    private String userName;
    private Integer userLevel;
    private Integer page = 1;
    private Integer pageSize = 10;
}