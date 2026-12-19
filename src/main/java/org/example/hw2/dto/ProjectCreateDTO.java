package org.example.hw2.dto;

import lombok.Data;

@Data
public class ProjectCreateDTO {
    private String name;
    private String description;
    private String leaderId;
}
