package org.example.hw2.controller;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.service.PermissionService;
import org.example.hw2.vo.ProjectSummaryVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProjectListController {
    private final PermissionService permissionService;

    @GetMapping("/api/projects")
    public List<ProjectSummaryVO> getProjects(@RequestAttribute("currentUser") CurrentUser user) {
        return permissionService.getVisibleProjects(user);
    }
}
