package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.dto.StageCreateDTO;
import org.example.hw2.entity.Project;
import org.example.hw2.entity.Stage;
import org.example.hw2.mapper.ProjectMapper;
import org.example.hw2.mapper.StageMapper;
import org.example.hw2.mapper.UserMapper;
import org.example.hw2.service.StageService;
import org.example.hw2.vo.StageVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StageServiceImpl implements StageService {

    private final StageMapper stageMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public StageVO createStage(CurrentUser currentUser, String projectId, StageCreateDTO dto) {

        // 项目存在？
        Project project = projectMapper.selectByIdForUpdate(projectId);
        if (project == null) {
            throw new BusinessException(404, "项目不存在");
        }

        // 校验权限
        boolean isAdmin = "admin".equals(currentUser.role());
        boolean isProjectLeader = "teacher".equals(currentUser.role())
                && currentUser.id().equals(project.getLeaderId());
        if (!isAdmin && !isProjectLeader) {
            throw new BusinessException(403, "无权为该项目创建阶段");
        }

        // 项目可被访问？
        if (!"open".equals(project.getStatus())) {
            throw new BusinessException(409, "项目已关闭");
        }

        // 校验阶段的各个属性
        if (!(dto.getName() instanceof String name)
                || name.isBlank()) {
            throw new BusinessException(400, "阶段名称不能为空且必须是字符串");
        }
        String trimmedName = name.strip();
        if (trimmedName.codePointCount(0, trimmedName.length()) > 30) {
            throw new BusinessException(400, "阶段名称不能超过30个字符");
        }
        if (!(dto.getDescription() instanceof String description)
                || description.codePointCount(0, description.length()) > 300) {
            throw new BusinessException(400, "阶段描述格式错误或超过300个字符");
        }

        // 校验学生负责人信息
        if (!dto.isLeaderProvider()) {
            throw new BusinessException(400, "缺少学生负责人字段");
        }

        PersonVO studentLeader = null;

        // 显式传入null时放行
        if (dto.getStudentLeaderId() != null) {

            if (!(dto.getStudentLeaderId() instanceof String studentId)
                    || studentId.isBlank()) {
                throw new BusinessException(400, "学生负责人ID格式错误");
            }

            CurrentUser student = userMapper.findCurrentUser(studentId);

            if (student == null || !"student".equals(student.role())) {
                throw new BusinessException(400, "负责人必须是已存在的学生");
            }

            studentLeader = new PersonVO(student.id(), student.name());
        }

        // 插入数据库
        Stage stage = new Stage();
        stage.setId("stage-" + UUID.randomUUID());
        stage.setProjectId(project.getId());
        stage.setName(trimmedName);
        stage.setDescription(description);
        stage.setStatus("open");
        stage.setCreatedBy(currentUser.id());
        stage.setStudentLeaderId(studentLeader == null ? null : studentLeader.id());
        stageMapper.insert(stage);

        // 组装返回
        StageVO vo = new StageVO();
        vo.setId(stage.getId());
        vo.setName(stage.getName());
        vo.setDescription(stage.getDescription());
        vo.setStatus(stage.getStatus());
        vo.setStudentLeader(studentLeader);
        vo.setCreatedBy(new PersonVO(currentUser.id(), currentUser.name()));
        vo.setTasks(List.of());

        return vo;
    }
}
