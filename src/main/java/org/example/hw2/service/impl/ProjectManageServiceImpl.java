package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.dto.ProjectCreateDTO;
import org.example.hw2.dto.ProjectUpdateDTO;
import org.example.hw2.entity.Project;
import org.example.hw2.mapper.ProjectMapper;
import org.example.hw2.mapper.UserMapper;
import org.example.hw2.service.ProjectManageService;
import org.example.hw2.service.support.ProjectAccessChecker;
import org.example.hw2.vo.ProjectSummaryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectManageServiceImpl implements ProjectManageService {
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final ProjectAccessChecker projectAccessChecker;

    @Override
    @Transactional
    public ProjectSummaryVO createProject(CurrentUser currentUser, ProjectCreateDTO dto) {
        // 没有权限则踢出
        if (!"admin".equals(currentUser.role())
                && !"teacher".equals(currentUser.role())) {
            throw new BusinessException(403, "无权限创建项目");
        }

        Project project = new Project();

        project.setId("project-" + UUID.randomUUID());
        project.setStatus("open");
        CurrentUser leader = validateAndFillProject(currentUser, dto, project);
        projectMapper.insert(project);

        ProjectSummaryVO vo = new ProjectSummaryVO();
        vo.setLeader(new PersonVO(leader.id(), leader.name()));
        vo.setId(project.getId());
        vo.setName(project.getName());
        vo.setDescription(project.getDescription());
        vo.setStatus(project.getStatus());
        return vo;
    }

    @Override
    @Transactional
    public void updateProject(CurrentUser currentUser, String projectId, ProjectUpdateDTO dto) {
        Project project = projectAccessChecker.requireWritableProject(currentUser, projectId);

        validateAndFillProject(currentUser, dto, project);

        projectMapper.updateById(project);
    }

    @Override
    @Transactional
    public void closeProject(CurrentUser currentUser, String projectId) {
        // 校验项目的各项状态
        projectAccessChecker.requireWritableProject(currentUser, projectId);

        // 把项目关掉
        projectMapper.closeProject(projectId);
    }

    private CurrentUser validateAndFillProject(CurrentUser currentUser,
                                               ProjectCreateDTO dto, Project project) {

        // 类型校验
        if (!(dto.getName() instanceof String name)
                || !(dto.getDescription() instanceof String description)
                || !(dto.getLeaderId() instanceof String leaderId)) {
            throw new BusinessException(400, "项目参数缺失或类型错误");
        }

        // 校验名字并使合法化
        String trimmedName = name.strip();
        if (trimmedName.isEmpty() || trimmedName.codePointCount(0, trimmedName.length()) > 40) {
            throw new BusinessException(400, "项目名称长度应为1至40个字符");
        }

        // 校验描述
        if (description.codePointCount(0, description.length()) > 500) {
            throw new BusinessException(400, "项目描述不能超过500个字符");
        }

        // 校验负责人
        CurrentUser leader = userMapper.findCurrentUser(leaderId);
        if (leader == null || !"teacher".equals(leader.role())) {
            throw new BusinessException(400, "项目负责人必须是已存在的教师");
        }
        if ("teacher".equals(currentUser.role())
                && !currentUser.id().equals(leader.id())) {
            throw new BusinessException(403, "教师只能指定自己为负责人");
        }

        project.setName(trimmedName);
        project.setDescription(description);
        project.setLeaderId(leader.id());

        return leader;
    }
}
