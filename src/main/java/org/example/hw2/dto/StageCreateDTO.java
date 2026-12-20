package org.example.hw2.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;

@Data
public class StageCreateDTO {
    private Object name;
    private Object description;
    private Object studentLeaderId;

    @JsonIgnore
    @Setter(AccessLevel.NONE)
    private boolean leaderProvided;

    // 若未上传studentLeaderId字段
    // 则未调用该方法，leaderProvided=false
    public void setStudentLeaderId(Object studentLeaderId) {
        this.studentLeaderId = studentLeaderId;
        this.leaderProvided = true;
    }
}
