package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.dto.StageCreateDTO;
import org.example.hw2.dto.StageUpdateDTO;
import org.example.hw2.entity.Project;
import org.example.hw2.entity.Stage;
import org.example.hw2.mapper.StageMapper;
import org.example.hw2.mapper.UserMapper;
import org.example.hw2.service.StageService;
import org.example.hw2.service.support.ProjectAccessChecker;
import org.example.hw2.vo.StageVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StageServiceImpl implements StageService {

    private final StageMapper stageMapper;
    private final ProjectAccessChecker projectAccessChecker;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public StageVO createStage(CurrentUser currentUser, String projectId, StageCreateDTO dto) {

        // 项目存在？
        Project project = projectAccessChecker.requireWritableProject(currentUser, projectId);

        // 插入数据库
        Stage stage = new Stage();

        PersonVO studentLeader = verifyAndModify(stage, dto);

        stage.setId("stage-" + UUID.randomUUID());
        stage.setProjectId(project.getId());
        stage.setStatus("open");
        stage.setCreatedBy(currentUser.id());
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

    @Override
    @Transactional
    public void updateStage(CurrentUser currentUser,
                            String stageId,
                            StageUpdateDTO dto) {

        // 查询并锁定阶段
        Stage stage = stageMapper.selectByIdForUpdate(stageId);

        if (stage == null) {
            throw new BusinessException(404, "阶段不存在");
        }

        // 校验权限、状态
        projectAccessChecker.requireWritableProject(
                currentUser, stage.getProjectId());

        if (!"open".equals(stage.getStatus())) {
            throw new BusinessException(409, "阶段已关闭");
        }

        // 校验并修改
        verifyAndModify(stage, dto);

        // 更新数据库
        stageMapper.updateStage(stage);
    }

    @Override
    @Transactional
    public void closeStage(CurrentUser currentUser, String stageId) {

        // 查询并锁定阶段
        Stage stage = stageMapper.selectByIdForUpdate(stageId);
        if (stage == null) {
            throw new BusinessException(404, "阶段不存在");
        }

        // 所属项目
        Project projectForUpdate = projectAccessChecker.getProjectForUpdate(stage.getProjectId());

        // 校验关闭权限
        boolean isAdmin = "admin".equals(currentUser.role());
        boolean isCreator = currentUser.id().equals(stage.getCreatedBy());
        if (!projectAccessChecker.canManage(currentUser, projectForUpdate)
                || !(isAdmin || isCreator)) {
            throw new BusinessException(403, "无权关闭该阶段");
        }

        // 校验项目状态
        projectAccessChecker.requireOpen(projectForUpdate);
        if (!"open".equals(stage.getStatus())) {
            throw new BusinessException(409, "阶段已关闭");
        }

        // 未关闭，则关闭
        stageMapper.closeStage(stageId);
    }

    private PersonVO verifyAndModify(Stage stage, StageCreateDTO dto) {

        // 校验阶段名称
        if (!(dto.getName() instanceof String name) || name.isBlank()) {
            throw new BusinessException(400, "阶段名称不能为空且必须是字符串");
        }

        String trimmedName = name.strip();
        if (trimmedName.codePointCount(0, trimmedName.length()) > 30) {
            throw new BusinessException(400, "阶段名称不能超过30个字符");
        }

        // 校验阶段描述
        if (!(dto.getDescription() instanceof String description)
                || description.codePointCount(0, description.length()) > 300) {
            throw new BusinessException(400, "阶段描述格式错误或超过300个字符");
        }

        // 校验是否提交学生负责人字段
        if (!dto.isLeaderProvided()) {
            throw new BusinessException(400, "缺少学生负责人字段");
        }

        PersonVO studentLeader = null;

        // 校验学生负责人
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

        // 填充允许编辑的字段
        stage.setName(trimmedName);
        stage.setDescription(description);
        stage.setStudentLeaderId(studentLeader == null ? null : studentLeader.id());

        return studentLeader;
    }
}
