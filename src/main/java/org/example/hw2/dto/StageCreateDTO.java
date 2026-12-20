package org.example.hw2.dto;

import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;

@Data
public class StageCreateDTO {
    private Object name;
    private Object description;
    private Object studentLeaderId;

    @Setter(AccessLevel.NONE)
    private boolean leaderProvider;

    // 若未上传studentLeaderId字段
    // 则未调用该方法，leaderProvider=false
    public void setStudentLeaderId(Object studentLeaderId) {
        this.studentLeaderId = studentLeaderId;
        this.leaderProvider = true;
    }
}
