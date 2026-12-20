package org.example.hw2.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.service.AuthService;
import org.example.hw2.service.ProjectDetailService;
import org.example.hw2.vo.ProjectDetailVO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProjectDetailController {
    private final ProjectDetailService projectDetailService;
    private final AuthService authService;
    @GetMapping("/projects/{projectId}")
    public ProjectDetailVO getProjectDetail(
            @PathVariable("projectId") String projectId,
            HttpServletRequest request) {
        CurrentUser user = authService.getCurrentUser(request);
        return projectDetailService.getProjectDetail(user, projectId);
    }
}