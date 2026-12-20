package org.example.hw2.vo;

import lombok.Data;
import org.example.hw2.common.PersonVO;

import java.util.List;

@Data
public class StageVO {
    private String id;
    private String name;
    private String description;
    private String status;
    private PersonVO studentLeader;
    private PersonVO createdBy;

    // 等待组员C的'TaskVO?'类
    private List<?> tasks;
}
