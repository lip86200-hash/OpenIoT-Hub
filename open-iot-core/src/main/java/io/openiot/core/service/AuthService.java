package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.openiot.common.exception.BizException;
import io.openiot.common.result.ErrorCode;
import io.openiot.core.entity.SysRole;
import io.openiot.core.entity.SysUser;
import io.openiot.core.entity.SysUserRole;
import io.openiot.core.mapper.SysRoleMapper;
import io.openiot.core.mapper.SysUserMapper;
import io.openiot.core.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService implements ApplicationRunner {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${openiot.admin.username:admin}")
    private String adminUsername;

    @Value("${openiot.admin.password:OpenIoT@2026}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        ensureDefaultAdmin();
    }

    public void ensureDefaultAdmin() {
        SysUser existing = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, adminUsername));
        if (existing != null) {
            return;
        }
        SysUser admin = new SysUser();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setNickname("系统管理员");
        admin.setStatus(1);
        userMapper.insert(admin);

        SysRole adminRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, "ROLE_ADMIN"));
        if (adminRole != null) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(admin.getId());
            ur.setRoleId(adminRole.getId());
            userRoleMapper.insert(ur);
        }
    }

    public SysUser verifyLogin(String username, String rawPassword) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        return user;
    }
}
