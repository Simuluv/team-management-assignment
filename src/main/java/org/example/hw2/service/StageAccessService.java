package org.example.hw2.service;

import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;

public interface StageAccessService {
    /**
     * 校验当前用户是否拥有指定阶段的任务写权限。
     * 调用方应在任务写操作的事务内调用此方法。
     *
     * @param user 当前登录用户
     * @param stageId 阶段ID
     * @throws BusinessException 404 阶段或项目不存在
     * @throws BusinessException 403 无操作权限
     * @throws BusinessException 409 项目或阶段已关闭
     */
    void requireTaskWrite(CurrentUser user, String stageId);
}
