package com.SmartAG.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserLoginVO {
    private String userId;
    private String userName;
    private int userLevel;
    private String token;
}
