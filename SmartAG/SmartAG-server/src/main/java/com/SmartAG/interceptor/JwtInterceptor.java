package com.SmartAG.interceptor;

import com.SmartAG.constant.JwtClaimsConstant;
import com.SmartAG.constant.MessageConstant;
import com.SmartAG.context.UserContext;
import com.SmartAG.properties.JwtProperties;
import com.SmartAG.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SecurityException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * jwt令牌校验的拦截器
 */
@Component
@Slf4j
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtProperties jwtProperties;

    /**
     * 校验jwt
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        log.info("配置值 tokenName={}, secretKey={}", jwtProperties.getTokenName(), jwtProperties.getSecretKey());
        //判断当前拦截到的是Controller的方法还是其他资源
        if (!(handler instanceof HandlerMethod)) {
            //当前拦截到的不是动态方法，直接放行
            return true;
        }

        //1、从请求头中获取令牌
        String token = request.getHeader(jwtProperties.getTokenName());

        // 检查token是否为空
        if (token == null || token.trim().isEmpty()) {
            log.error("Token为空: {}", token);
            response.setStatus(401);
            response.getWriter().write(MessageConstant.USER_NOT_LOGIN);
            return false;
        }

        //2、校验令牌
        try {
            log.info("jwt校验:{}", token);
            Claims claims = JwtUtil.parseJWT(jwtProperties.getSecretKey(), token);
            String userId = claims.get(JwtClaimsConstant.USER_ID).toString();
            String userName = claims.get(JwtClaimsConstant.USER_NAME).toString();
            Integer userLevel = Integer.parseInt(claims.get(JwtClaimsConstant.USER_LEVEL).toString());
            // 设置到ThreadLocal
            UserContext.setUserId(userId);
            UserContext.setUsername(userName);
            UserContext.setUserLevel(userLevel);
            log.info("当前用户id:{},用户等级：{}", userId,userLevel);

            //3、通过，放行
            return true;
        } catch (ExpiredJwtException ex) {
            log.error("JWT令牌已过期: {}", ex.getMessage());
            response.setStatus(401);
            response.getWriter().write("Token已过期");
            return false;
        } catch (MalformedJwtException ex) {
            log.error("JWT令牌格式错误: {}", ex.getMessage());
            response.setStatus(401);
            response.getWriter().write("Token格式错误");
            return false;
        } catch (SecurityException ex) {
            log.error("JWT签名验证失败: {}", ex.getMessage());
            response.setStatus(401);
            response.getWriter().write("Token签名验证失败");
            return false;
        } catch (Exception ex) {
            //4、不通过，响应401状态码
            log.error("JWT验证失败: {}", ex.getMessage());
            response.setStatus(401);
            response.getWriter().write(MessageConstant.USER_NOT_LOGIN);
            return false;
        }
    }

    /**
     * 在请求完成后清理线程局部变量，防止内存泄漏
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserContext.clear();
    }
}