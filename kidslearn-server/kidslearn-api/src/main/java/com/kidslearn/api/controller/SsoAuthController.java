package com.kidslearn.api.controller;

import com.kidslearn.api.dto.auth.TokenVO;
import com.kidslearn.api.service.AuthService;
import com.kidslearn.api.service.impl.SsoOidcService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.util.Map;

import static com.kidslearn.api.service.impl.SsoOidcService.rolesClaim;
import static com.kidslearn.api.service.impl.SsoOidcService.stringClaim;
import static com.kidslearn.api.service.impl.SsoOidcService.urlEncode;

/**
 * pnkx 统一登录（SSO）入口：
 * /api/v1/auth/sso/login → 302 pnkx 授权页；
 * /api/v1/auth/sso/callback → 换用户信息、映射本地账号、签发本系统双 token，
 * 经 URL fragment 回跳前端（fragment 不进服务端访问日志）。
 * 路径在 /api/v1/auth/** 白名单内，无需改拦截器。
 */
@RestController
@RequestMapping("/api/v1/auth/sso")
public class SsoAuthController {

    private static final Logger log = LoggerFactory.getLogger(SsoAuthController.class);

    private final AuthService authService;
    private final SsoOidcService ssoOidcService;

    @Value("${sso.frontend-uri:http://localhost:9084}")
    private String frontendUri;

    public SsoAuthController(AuthService authService, SsoOidcService ssoOidcService) {
        this.authService = authService;
        this.ssoOidcService = ssoOidcService;
    }

    @GetMapping("/login")
    public void login(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!ssoOidcService.enabled()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "SSO 未启用");
            return;
        }
        response.sendRedirect(ssoOidcService.buildAuthorizeUrl(callbackUri(request)));
    }

    @GetMapping("/callback")
    public void callback(@RequestParam(value = "code", required = false) String code,
                         @RequestParam(value = "state", required = false) String state,
                         @RequestParam(value = "error", required = false) String error,
                         HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!ssoOidcService.enabled()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "SSO 未启用");
            return;
        }
        if (error != null) {
            redirectFailure(response, "pnkx 授权失败：" + error);
            return;
        }
        if (code == null || !ssoOidcService.consumeState(state)) {
            redirectFailure(response, "SSO 状态校验失败，请重新登录");
            return;
        }
        try {
            Map<String, Object> claims = ssoOidcService.exchangeCodeForUserInfo(code, callbackUri(request));
            TokenVO token = authService.loginWithSso(
                    stringClaim(claims, "sub"),
                    stringClaim(claims, "preferred_username"),
                    stringClaim(claims, "name"),
                    rolesClaim(claims).contains("admin"));
            String userJson = userJson(token);
            response.sendRedirect(frontendUri + "/sso/callback#access_token=" + token.getAccessToken()
                    + "&refresh_token=" + token.getRefreshToken()
                    + "&expires_in=" + token.getExpiresIn()
                    + "&user=" + urlEncode(userJson));
        } catch (Exception e) {
            log.error("SSO 登录失败", e);
            redirectFailure(response, "SSO 登录失败：" + e.getMessage());
        }
    }

    private String callbackUri(HttpServletRequest request) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/auth/sso/callback").build().toUriString();
    }

    private void redirectFailure(HttpServletResponse response, String message) throws IOException {
        response.sendRedirect(frontendUri + "/login?sso_error=" + urlEncode(message));
    }

    /**
     * 最小用户信息（管理后台还需要完整信息的会再调 /user/info 之类的接口；
     * 这里给足路由守卫与权限判断所需字段）
     */
    private String userJson(TokenVO token) {
        Object userInfo = token.getUserInfo();
        StringBuilder sb = new StringBuilder("{");
        if (userInfo instanceof com.kidslearn.api.dto.user.UserVO vo) {
            sb.append("\"userId\":").append(vo.getUserId() == null ? "null" : vo.getUserId())
                    .append(",\"nickname\":\"").append(escape(vo.getNickname())).append("\"")
                    .append(",\"userType\":").append(vo.getUserType() == null ? 1 : vo.getUserType())
                    .append(",\"avatar\":\"").append(escape(vo.getAvatar())).append("\"")
                    .append(",\"permissions\":[");
            if (vo.getPermissions() != null) {
                sb.append(vo.getPermissions().stream()
                        .map(p -> "\"" + escape(p) + "\"")
                        .reduce((a, b) -> a + "," + b).orElse(""));
            }
            sb.append("]");
        }
        return sb.append("}").toString();
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
