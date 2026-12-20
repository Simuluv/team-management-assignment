package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.vo.ProjectSummaryVO;

import java.util.List;

public interface PermissionService {
    List<ProjectSummaryVO> getVisibleProjects(CurrentUser user);

    boolean canViewProject(CurrentUser user, String projectId);
}
