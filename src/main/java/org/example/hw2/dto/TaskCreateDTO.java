package org.example.hw2.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class TaskCreateDTO {
    private String name;
    private String description;
    private List<Integer> weeks;
    private List<TaskAssigneeDTO> assignees;
}
