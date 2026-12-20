package org.example.hw2.vo;

import lombok.Data;
import org.example.hw2.common.PersonVO;

@Data
public class ProjectSummaryVO {
    private String id;
    private String name;
    private String description;
    private PersonVO leader;
    private String status;
}
