package com.kidslearn.api.service;

import com.kidslearn.api.dto.auth.LoginDTO;
import com.kidslearn.api.dto.auth.RegisterDTO;
import com.kidslearn.api.dto.auth.TokenVO;

public interface AuthService {

    TokenVO login(LoginDTO dto);

    TokenVO register(RegisterDTO dto);

    TokenVO refreshToken(String refreshToken);

    void verifyPassword(Long userId, String password);

    void logout(Long userId, String currentToken);

    /**
     * 发送手机验证码
     * @param phone 手机号
     */
    void resetPassword(String phone, String verifyCode, String newPassword);

    /**
     * pnkx 统一登录（OIDC）：按 sso_id 查号，未命中 JIT 建号（含默认学习档案），
     * 签发本系统双 token
     *
     * @param ssoId             pnkx userId（OIDC sub）
     * @param preferredUsername pnkx 用户名
     * @param displayName       pnkx 昵称
     * @param pnkxAdmin         pnkx 侧是否 admin 角色（建号时映射 userType=3）
     */
    TokenVO loginWithSso(String ssoId, String preferredUsername, String displayName, boolean pnkxAdmin);
}
