package com.SmartAG.mapper;

import com.SmartAG.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {

    // 原有的简单方法可以继续使用注解
    User selectByIdAndPassword(@Param("userId") String userId,
                               @Param("password") String password);

    void insert(User user);

    Integer selectLevelById(@Param("userId") String userId);

    boolean existsByUserId(@Param("userId") String userId);

    // 复杂的方法使用XML配置
    Long countByCondition(User user);

    List<User> selectByCondition(@Param("user") User user,
                                 @Param("offset") int offset,
                                 @Param("pageSize") int pageSize);

    int update(User user);

    List<com.SmartAG.vo.UserVO> selectAll();

    int deleteById(@Param("userId") String userId);
}