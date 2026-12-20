package org.example.hw2.service.support;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.entity.Project;
import org.example.hw2.mapper.ProjectMapper;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProjectAccessChecker {

    private final ProjectMapper projectMapper;

    // 查询项目并加锁
    public Project getProjectForUpdate(String projectId) {
        Project project = projectMapper.selectByIdForUpdate(projectId);

        if (project == null) {
            throw new BusinessException(404, "项目不存在");
        }

        return project;
    }

    // 校验权限
    public boolean canManage(CurrentUser user, Project project) {

        boolean isAdmin = "admin".equals(user.role());

        boolean isProjectLeader = "teacher".equals(user.role())
                && user.id().equals(project.getLeaderId());

        return isAdmin || isProjectLeader;
    }

    // 校验项目状态
    public void requireOpen(Project project) {

        if (!"open".equals(project.getStatus())) {
            throw new BusinessException(409, "项目已关闭");
        }
    }

    // 完整的项目写权限校验
    public Project requireWritableProject(
            CurrentUser user, String projectId) {

        Project project = getProjectForUpdate(projectId);

        if (!canManage(user, project)) {
            throw new BusinessException(403, "无权管理该项目");
        }

        requireOpen(project);

        return project;
    }
}
