package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.entity.Project;
import org.example.hw2.entity.Stage;
import org.example.hw2.mapper.ProjectMapper;
import org.example.hw2.mapper.StageMapper;
import org.example.hw2.service.StageAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StageAccessServiceImpl implements StageAccessService {
    //阶段写权限规则

    private final StageMapper stageMapper;
    private final ProjectMapper projectMapper;

    @Override
    @Transactional
    public void requireTaskWrite(CurrentUser user, String stageId) {
        Stage stage = stageMapper.selectByIdForUpdate(stageId);

        // 查询阶段及所属项目
        if (stage == null) {
            throw new BusinessException(404, "阶段不存在");
        }

        Project project = projectMapper.selectByIdForUpdate(stage.getProjectId());
        if (project == null) {
            throw new BusinessException(404, "所属项目不存在");
        }

        // 校验用户权限
        boolean isAdmin = "admin".equals(user.role());
        boolean isProjectLeader = "teacher".equals(user.role())
                        && user.id().equals(project.getLeaderId());
        boolean isStageLeader = "student".equals(user.role())
                        && user.id().equals(stage.getStudentLeaderId());

        if (!isAdmin && !isProjectLeader && !isStageLeader) {
            throw new BusinessException(403, "无权操作该阶段的任务");
        }

        // 校验项目、阶段状态
        if (!"open".equals(project.getStatus())) {
            throw new BusinessException(409, "项目已关闭，禁止修改任务");
        }

        if (!"open".equals(stage.getStatus())) {
            throw new BusinessException(409, "阶段已关闭，禁止修改任务");
        }
    }
}
