package org.example.hw2.vo;
import lombok.Data;
import org.example.hw2.common.PersonVO;
import java.util.List;
@Data
public class ProjectDetailVO {
    private String id;
    private String name;
    private String description;
    private PersonVO leader;
    private String status;
    private List<StageDetailVO> stages;
}