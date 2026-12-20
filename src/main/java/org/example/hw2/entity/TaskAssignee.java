package org.example.hw2.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
@TableName("task_assignees")
public class TaskAssignee {
    private String taskId;
    private String personId;
    private String goal;
    private Integer progress;
}
