package com.enterprise.common.security.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprise.common.security.domain.SysUser;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 用户 Mapper 接口
 *
 * @author Enterprise AI Team
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 根据用户名查询用户
     */
    @Select("SELECT id, username, password, email, phone, role, status, avatar, " +
            "oauth2_provider, oauth2_id, " +
            "last_login_time, created_at as create_time, updated_at as update_time " +
            "FROM user WHERE username = #{username}")
    SysUser selectByUsername(@Param("username") String username);

    /**
     * 根据邮箱查询用户
     */
    @Select("SELECT id, username, password, email, phone, role, status, avatar, " +
            "oauth2_provider, oauth2_id, " +
            "last_login_time, created_at as create_time, updated_at as update_time " +
            "FROM user WHERE email = #{email}")
    SysUser selectByEmail(@Param("email") String email);

    /**
     * 根据ID查询用户
     */
    @Select("SELECT id, username, password, email, phone, role, status, avatar, nickname, " +
            "oauth2_provider, oauth2_id, " +
            "last_login_time, created_at as create_time, updated_at as update_time " +
            "FROM user WHERE id = #{id}")
    SysUser selectById(@Param("id") Long id);

    /**
     * 获取用户角色
     */
    @Select("SELECT role FROM user WHERE id = #{userId}")
    String selectRoleByUserId(@Param("userId") Long userId);

    /**
     * 获取用户权限（基于角色）
     */
    @Select("SELECT DISTINCT p.permission_code FROM user_role ur " +
            "JOIN role_permission rp ON ur.role_id = rp.role_id " +
            "JOIN permission p ON rp.permission_id = p.id " +
            "WHERE ur.user_id = #{userId}")
    Set<String> selectPermissionsByUserId(@Param("userId") Long userId);

    /**
     * 更新最后登录时间
     */
    @Update("UPDATE user SET last_login_time = #{loginTime}, last_login_ip = #{ip} WHERE id = #{userId}")
    int updateLastLogin(@Param("userId") Long userId, @Param("ip") String ip, 
                       @Param("loginTime") LocalDateTime loginTime);

    /**
     * 更新用户信息
     */
    @Update("UPDATE user SET nickname = #{nickname}, email = #{email}, avatar = #{avatar}, " +
            "updated_at = NOW() WHERE id = #{id}")
    int updateUserInfo(@Param("id") Long id, @Param("nickname") String nickname, 
                       @Param("email") String email, @Param("avatar") String avatar);

    /**
     * 更新密码
     */
    @Update("UPDATE user SET password = #{password}, updated_at = NOW() WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    /**
     * 创建用户
     */
    @Insert("INSERT INTO user (username, password, email, phone, role, status, nickname, avatar, oauth2_provider, oauth2_id) " +
            "VALUES (#{username}, #{password}, #{email}, #{phone}, #{role}, #{status}, #{nickname}, #{avatar}, #{oauth2Provider}, #{oauth2Id})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUser(SysUser user);

    /**
     * 检查用户名是否存在
     */
    @Select("SELECT COUNT(1) FROM user WHERE username = #{username}")
    int countByUsername(@Param("username") String username);

    /**
     * 检查邮箱是否存在
     */
    @Select("SELECT COUNT(1) FROM user WHERE email = #{email}")
    int countByEmail(@Param("email") String email);

    /**
     * 更新用户状态
     */
    @Update("UPDATE user SET status = #{status}, updated_at = NOW() WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

        /**
         * 更新 OAuth2 信息
         */
        @Update("UPDATE user SET oauth2_provider = #{provider}, oauth2_id = #{providerId}, avatar = #{avatar}, updated_at = NOW() WHERE id = #{id}")
        int updateOAuth2Info(@Param("id") Long id,
                                                 @Param("provider") String provider,
                                                 @Param("providerId") String providerId,
                                                 @Param("avatar") String avatar);
}
