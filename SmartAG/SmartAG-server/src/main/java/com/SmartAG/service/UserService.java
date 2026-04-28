package com.SmartAG.service;

import com.SmartAG.dto.UserLoginDto;
import com.SmartAG.dto.UserQueryDto;
import com.SmartAG.dto.UserRegisterDto;
import com.SmartAG.dto.UserUpdateDto;
import com.SmartAG.result.Result;
import com.SmartAG.vo.PageResultVO;
import com.SmartAG.vo.UserLoginVO;
import com.SmartAG.vo.UserVO;
import org.springframework.stereotype.Service;

@Service
public interface UserService {
    Result<UserLoginVO> login(UserLoginDto userLoginDto);

    Result<String> register(UserRegisterDto userRegisterDto);

    Result<PageResultVO<UserVO>> pageQuery(UserQueryDto userQueryDto);

    Result<String> update(UserUpdateDto userUpdateDto);

    Result<java.util.List<UserVO>> listAll();

    Result<String> delete(String userId);
}
