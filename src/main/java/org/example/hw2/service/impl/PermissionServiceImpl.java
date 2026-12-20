package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.mapper.ProjectListMapper;
import org.example.hw2.service.PermissionService;
import org.example.hw2.vo.ProjectSummaryVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {
    private final ProjectListMapper projectListMapper;

    @Override
    public List<ProjectSummaryVO> getVisibleProjects(CurrentUser user) {
        return projectListMapper.findVisibleProjects(user);
    }

    @Override
    public boolean canViewProject(CurrentUser user, String projectId) {
        return projectListMapper.canViewProject(user, projectId);
    }
}
