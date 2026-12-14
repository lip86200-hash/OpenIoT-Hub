package io.openiot.app.controller;

import io.openiot.app.security.JwtTokenProvider;
import io.openiot.common.result.Result;
import io.openiot.core.entity.SysUser;
import io.openiot.core.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "认证管理")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider tokenProvider;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        SysUser user = authService.verifyLogin(req.getUsername(), req.getPassword());
        String token = tokenProvider.createToken(user.getId(), user.getUsername());
        return Result.ok(Map.of(
                "token", token,
                "username", user.getUsername(),
                "nickname", user.getNickname()
        ));
    }

    @Operation(summary = "获取当前登录用户")
    @GetMapping("/me")
    public Result<Map<String, Object>> me(Authentication authentication) {
        return Result.ok(Map.of("username", authentication.getName()));
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }
}
