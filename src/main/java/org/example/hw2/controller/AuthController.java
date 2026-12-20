package org.example.hw2.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.service.AuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    public CurrentUser login(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        if (!(body.get("username") instanceof String username)
                || !(body.get("password") instanceof String password)) {
            throw new BusinessException(400, "用户名和密码必须是字符串");
        }
        return authService.login(username, password, request);
    }

    @GetMapping("/me")
    public CurrentUser me(HttpServletRequest request) {
        return authService.getCurrentUser(request);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        ResponseCookie cookie = ResponseCookie.from("JSESSIONID", "")
                .path("/").httpOnly(true).sameSite("Lax").maxAge(0).build();
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
    }
}
