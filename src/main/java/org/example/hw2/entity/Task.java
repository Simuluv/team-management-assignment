package org.example.hw2.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
@TableName("tasks")
public class Task {
    private String id;
    private String stageId;
    private String name;
    private String description;
    private String weeks;
}
