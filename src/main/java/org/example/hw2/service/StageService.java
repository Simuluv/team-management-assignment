package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.StageCreateDTO;
import org.example.hw2.dto.StageUpdateDTO;
import org.example.hw2.vo.StageVO;

public interface StageService {
    StageVO createStage(CurrentUser currentUser, String projectId, StageCreateDTO dto);

    void updateStage(CurrentUser currentUser, String stageId, StageUpdateDTO dto);

    void closeStage(CurrentUser currentUser, String stageId);
}
