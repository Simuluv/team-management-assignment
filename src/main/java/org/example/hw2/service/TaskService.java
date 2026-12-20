package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.TaskCreateDTO;
import org.example.hw2.vo.TaskVO;

public interface TaskService {
    TaskVO createTask(CurrentUser user, String stageId, TaskCreateDTO dto);
    void updateTask(CurrentUser user, String taskId, TaskCreateDTO dto);
    void deleteTask(CurrentUser user, String taskId);
    void updateProgress(CurrentUser user, String taskId, String personId, Object progress);
}