package com.enterprise.common.security.filter;

import com.enterprise.common.security.domain.LoginUser;
import com.enterprise.common.security.jwt.JwtTokenProvider;
import com.enterprise.common.security.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * JWT 认证过滤器
 * Validates JWT tokens and sets authentication in SecurityContext
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "app.security.enabled",
    havingValue = "true",
    matchIfMissing = false
)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserService userService;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        
        try {
            String token = extractToken(request);
            
            if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
                // Check if token is blacklisted
                if (userService.isTokenBlacklisted(token)) {
                    log.warn("Token is blacklisted");
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }
                
                // 从 token 中获取用户信息
                Long userId = jwtTokenProvider.getUserIdFromToken(token);
                String username = jwtTokenProvider.getUsernameFromToken(token);
                
                // 获取完整的 LoginUser 对象（包含角色和权限）
                LoginUser loginUser = userService.getLoginUser(userId, token);
                
                if (loginUser != null) {
                    // 创建权限列表
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    
                    // 添加角色
                    Set<String> roles = loginUser.getRoles();
                    if (roles != null) {
                        for (String role : roles) {
                            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                        }
                    }
                    
                    // 添加权限
                    Set<String> permissions = loginUser.getPermissions();
                    if (permissions != null) {
                        for (String permission : permissions) {
                            authorities.add(new SimpleGrantedAuthority(permission));
                        }
                    }
                    
                    // 创建认证对象，使用 LoginUser 作为 principal
                    UsernamePasswordAuthenticationToken authentication = 
                            new UsernamePasswordAuthenticationToken(loginUser, token, authorities);
                    
                    // 设置到 Security 上下文
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    
                    log.debug("JWT 认证成功: userId={}, username={}", userId, username);
                }
            }
        } catch (Exception e) {
            log.error("JWT 认证失败: {}", e.getMessage());
            SecurityContextHolder.clearContext();
        }
        
        filterChain.doFilter(request, response);
    }

    /**
     * 从请求头中提取 token
     */
    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // OAuth2 相关路径不需要 JWT 过滤
        return path.startsWith("/oauth2/") || path.startsWith("/login/oauth2/");
    }
}
