package org.example.hw2.vo;

import lombok.Data;
import org.example.hw2.common.PersonVO;

@Data
public class TaskAssigneeVO {
    private PersonVO person;
    private String goal;
    private Integer progress;
}
