package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.vo.ProjectDetailVO;

public interface ProjectDetailService {
    ProjectDetailVO getProjectDetail(CurrentUser user, String projectId);
}