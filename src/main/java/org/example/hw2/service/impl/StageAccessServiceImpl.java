package org.example.hw2.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.entity.Project;
import org.example.hw2.entity.Stage;
import org.example.hw2.mapper.StageMapper;
import org.example.hw2.service.StageAccessService;
import org.example.hw2.service.support.ProjectAccessChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StageAccessServiceImpl implements StageAccessService {
    //阶段写权限规则

    private final StageMapper stageMapper;
    private final ProjectAccessChecker projectAccessChecker;

    @Override
    @Transactional
    public void requireTaskWrite(CurrentUser user, String stageId) {
        Stage stage = stageMapper.selectByIdForUpdate(stageId);

        // 查询阶段及所属项目
        if (stage == null) {
            throw new BusinessException(404, "阶段不存在");
        }

        Project project = projectAccessChecker.getProjectForUpdate(stage.getProjectId());

        boolean isStageLeader = "student".equals(user.role())
                && user.id().equals(stage.getStudentLeaderId());

        if (!projectAccessChecker.canManage(user, project)
                && !isStageLeader) {
            throw new BusinessException(403, "无权操作该阶段的任务");
        }

        projectAccessChecker.requireOpen(project);

        if (!"open".equals(stage.getStatus())) {
            throw new BusinessException(409, "阶段已关闭");
        }
    }
}
