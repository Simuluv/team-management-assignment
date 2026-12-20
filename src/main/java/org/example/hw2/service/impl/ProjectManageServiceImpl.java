package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.dto.ProjectCreateDTO;
import org.example.hw2.entity.Project;
import org.example.hw2.mapper.ProjectMapper;
import org.example.hw2.mapper.UserMapper;
import org.example.hw2.service.ProjectManageService;
import org.example.hw2.vo.ProjectSummaryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectManageServiceImpl implements ProjectManageService {
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public ProjectSummaryVO createProject(CurrentUser currentUser, ProjectCreateDTO dto) {
        // 没有权限则踢出
        if (!"admin".equals(currentUser.role())
                && !"teacher".equals(currentUser.role())) {
            throw new BusinessException(403, "无权限创建项目");
        }

        // 校验名字并使合法化
        String name = dto.getName();
        if (name == null || name.isBlank()) {
            throw new BusinessException(400, "项目名称不能为空");
        }
        String trimmedName = name.strip();
        if (trimmedName.codePointCount(0, trimmedName.length()) > 40) {
            throw new BusinessException(400, "项目名称不能超过40个字符");
        }

        // 校验描述
        String description = dto.getDescription();
        if (description == null || description.codePointCount(0, description.length()) > 500) {
            throw new BusinessException(400, "项目描述不能为空值且不能超过500个字符");
        }

        // 校验负责人
        String leaderId = dto.getLeaderId();
        CurrentUser leader = userMapper.findCurrentUser(leaderId);
        if (leader == null || !"teacher".equals(leader.role())) {
            throw new BusinessException(400, "项目负责人必须是已存在的教师");
        }
        if ("teacher".equals(currentUser.role())
                && !currentUser.id().equals(leader.id())) {
            throw new BusinessException(403, "教师只能创建由自己负责的项目");
        }

        Project project = new Project();
        project.setId("project-" + UUID.randomUUID());
        project.setName(trimmedName);
        project.setDescription(description);
        project.setLeaderId(leader.id());
        project.setStatus("open");
        projectMapper.insert(project);

        ProjectSummaryVO vo = new ProjectSummaryVO();
        vo.setId(project.getId());
        vo.setName(project.getName());
        vo.setDescription(project.getDescription());
        vo.setStatus(project.getStatus());
        vo.setLeader(new PersonVO(leader.id(), leader.name()));
        return vo;
    }
}
