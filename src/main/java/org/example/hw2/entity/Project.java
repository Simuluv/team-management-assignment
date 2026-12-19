package org.example.hw2.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("projects")
public class Project {
    private String id;
    private String name;
    private String description;
    private String leaderId;
    private String status;
}
