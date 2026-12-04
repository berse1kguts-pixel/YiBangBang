package com.ybb.mes.common.auth;

import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.result.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * 登录鉴权拦截器：校验令牌并按接口前缀校验用户类型
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final String PLATFORM_PREFIX = "/api/admin";
    private static final String TENANT_PREFIX = "/api/tenant";

    private final JwtTokenUtil jwtTokenUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String token = resolveToken(request);
        LoginUser user = jwtTokenUtil.parse(token);
        if (user == null) {
            writeError(response, 401, "登录已失效，请重新登录");
            return false;
        }

        String path = request.getRequestURI();
        if (path.startsWith(PLATFORM_PREFIX) && !UserType.PLATFORM.equals(user.getUserType())) {
            writeError(response, 403, "无权访问平台端接口");
            return false;
        }
        if (path.startsWith(TENANT_PREFIX) && !UserType.TENANT.equals(user.getUserType())) {
            writeError(response, 403, "无权访问企业端接口");
            return false;
        }

        AuthContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7).trim();
        }
        String token = request.getHeader("X-Token");
        return token != null ? token : request.getParameter("token");
    }

    private void writeError(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(JSON.toJSONString(R.fail(code, message)));
    }
}
