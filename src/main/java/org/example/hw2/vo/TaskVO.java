package org.example.hw2.vo;

import lombok.Data;

import java.util.List;

@Data
public class TaskVO {
    private String id;
    private String name;
    private String description;
    private List<Integer> weeks;
    private List<TaskAssigneeVO> assignees;
}
