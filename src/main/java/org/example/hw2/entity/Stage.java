package org.example.hw2.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("stages")
public class Stage {
    private String id;
    private String projectId;
    private String name;
    private String description;
    private String studentLeaderId;
    private String createdBy;
    private String status;
}
