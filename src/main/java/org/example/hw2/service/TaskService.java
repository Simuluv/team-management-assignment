package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.TaskCreateDTO;
import org.example.hw2.vo.TaskVO;

public interface TaskService {
    TaskVO createTask(CurrentUser user, String stageId, TaskCreateDTO dto);
}
