package com.enterprise.common.security.oauth2;

import com.enterprise.common.security.jwt.JwtTokenProvider;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Map;

/**
 * OAuth2 登录成功处理器
 * 处理 Google/Microsoft 登录成功后的逻辑
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final OAuth2UserService oAuth2UserService;

    @Value("${app.oauth2.redirect-uri:http://localhost:5173/oauth2/callback}")
    private String frontendRedirectUri;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        
        if (authentication instanceof OAuth2AuthenticationToken oauthToken) {
            OAuth2User oAuth2User = oauthToken.getPrincipal();
            String provider = oauthToken.getAuthorizedClientRegistrationId(); // "google" or "microsoft"
            
            log.info("OAuth2 登录成功: provider={}, user={}", provider, oAuth2User.getName());
            
            // 提取用户信息
            OAuth2UserInfo userInfo = extractUserInfo(provider, oAuth2User.getAttributes());
            
            // 创建或更新用户
            Long userId = oAuth2UserService.processOAuth2User(provider, userInfo);
            
            // 生成 JWT token
            String accessToken = jwtTokenProvider.generateToken(userId, userInfo.getEmail());
            String refreshToken = jwtTokenProvider.generateRefreshToken(userId, userInfo.getEmail());
            
            // 重定向到前端，携带 token
            String redirectUrl = UriComponentsBuilder.fromUriString(frontendRedirectUri)
                    .queryParam("token", accessToken)
                    .queryParam("refreshToken", refreshToken)
                    .queryParam("provider", provider)
                    .build().toUriString();
            
            log.info("重定向到前端: {}", redirectUrl);
            getRedirectStrategy().sendRedirect(request, response, redirectUrl);
        }
    }

    /**
     * 从不同 OAuth2 提供商提取用户信息
     */
    private OAuth2UserInfo extractUserInfo(String provider, Map<String, Object> attributes) {
        return switch (provider.toLowerCase()) {
            case "google" -> OAuth2UserInfo.builder()
                    .providerId((String) attributes.get("sub"))
                    .email((String) attributes.get("email"))
                    .name((String) attributes.get("name"))
                    .avatar((String) attributes.get("picture"))
                    .provider(provider)
                    .build();
            case "microsoft" -> OAuth2UserInfo.builder()
                    .providerId((String) attributes.get("sub"))
                    .email((String) attributes.get("email"))
                    .name((String) attributes.get("name"))
                    .avatar(null) // Microsoft 需要额外 API 获取头像
                    .provider(provider)
                    .build();
            default -> throw new IllegalArgumentException("不支持的 OAuth2 提供商: " + provider);
        };
    }
}
