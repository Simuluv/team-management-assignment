package org.example.hw2.service;

import jakarta.servlet.http.HttpServletRequest;
import org.example.hw2.common.CurrentUser;

public interface AuthService {
    public CurrentUser login(String username, String password, HttpServletRequest request);

    public CurrentUser getCurrentUser(HttpServletRequest request);
}
