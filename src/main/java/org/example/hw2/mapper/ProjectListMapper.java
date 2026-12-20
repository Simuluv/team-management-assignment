package org.example.hw2.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.vo.ProjectSummaryVO;

import java.util.List;

public interface ProjectListMapper {
    List<ProjectSummaryVO> findVisibleProjects(@Param("user") CurrentUser user);

    boolean canViewProject(@Param("user") CurrentUser user, @Param("projectId") String projectId);
}
