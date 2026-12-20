package org.example.hw2.service;

import org.example.hw2.common.CurrentUser;

public interface StageAccessService {
    void requireTaskWrite(CurrentUser user, String stageId);
}
