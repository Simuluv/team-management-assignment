package org.example.hw2.vo;

import lombok.Data;
import org.example.hw2.common.PersonVO;

import java.util.List;

@Data
public class StageDetailVO {
    private String id;
    private String name;
    private String description;
    private String status;
    private PersonVO studentLeader;
    private PersonVO createdBy;
    private List<TaskVO> tasks;
}