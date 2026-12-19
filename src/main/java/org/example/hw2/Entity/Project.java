package org.example.hw2.Entity;

import lombok.Data;

@Data
public class Project {
    private String id;
    private String name;
    private String description;
    private String leaderId;
    private String status;
}
