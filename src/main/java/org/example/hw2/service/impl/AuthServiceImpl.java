package org.example.hw2.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.example.hw2.mapper.UserMapper;
import org.example.hw2.service.AuthService;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.entity.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public CurrentUser login(String username, String password, HttpServletRequest request) {
        username = username.strip();
        if (username.isEmpty() || username.length() > 50) {
            throw new BusinessException(400, "用户名长度应为 1 到 50 个字符");
        }
        if (password.isEmpty() || password.length() > 128) {
            throw new BusinessException(400, "密码长度应为 1 到 128 个字符");
        }

        User user = userMapper.findByUsername(username);
        if (user == null || !encoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        request.getSession().setAttribute("userId", user.getId());
        return new CurrentUser(user.getId(), user.getName(), user.getRole());
    }

    @Override
    public CurrentUser getCurrentUser(HttpServletRequest request) {
        CurrentUser user = (CurrentUser) request.getAttribute("currentUser");
        if (user != null) {
            return user;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            throw new BusinessException(401, "请先登录");
        }

        String id = (String) session.getAttribute("userId");
        user = userMapper.findCurrentUser(id);
        if (user == null) {
            session.invalidate();
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        request.setAttribute("currentUser", user);
        return user;
    }
}
