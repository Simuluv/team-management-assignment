package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.ProjectCreateDTO;
import org.example.hw2.vo.ProjectSummaryVO;

public interface ProjectManageService {
    ProjectSummaryVO createProject(CurrentUser currentUser, ProjectCreateDTO dto);
}
