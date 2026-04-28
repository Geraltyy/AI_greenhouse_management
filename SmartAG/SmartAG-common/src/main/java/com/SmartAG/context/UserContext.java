package com.SmartAG.context;
import org.springframework.stereotype.Component;

@Component
// ThreadLocal 存储当前操作用户
public class UserContext {

    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();
    private static final ThreadLocal<Integer> USERLEVEL = new ThreadLocal<>();

    public static void setUserId(String userId) {
        USER_ID.set(userId);
    }

    public static String getUserId() {
        return USER_ID.get();
    }

    public static void setUsername(String username) {
        USERNAME.set(username);
    }

    public static String getUsername() {
        return USERNAME.get();
    }

    public static void setUserLevel(Integer userlevel) {
        USERLEVEL.set(userlevel);
    }
    public static Integer getUserLevel() {
        return USERLEVEL.get();
    }

    public static void clear() {
        USER_ID.remove();
        USERNAME.remove();
        USERLEVEL.remove();
    }

}