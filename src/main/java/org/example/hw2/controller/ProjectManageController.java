package org.example.hw2.controller;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.ProjectCreateDTO;
import org.example.hw2.service.ProjectManageService;
import org.example.hw2.vo.ProjectSummaryVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectManageController {
    private final ProjectManageService projectManageService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectSummaryVO createProject(
            @RequestAttribute("currentUser") CurrentUser currentUser,
            @RequestBody Map<String, Object> body) {

        if (!(body.get("name") instanceof String name)
                || !(body.get("description") instanceof String description)
                || !(body.get("leaderId") instanceof String leaderId)) {
            throw new BusinessException(400, "项目参数缺失或类型错误");
        }

        ProjectCreateDTO dto = new ProjectCreateDTO();
        dto.setName(name);
        dto.setDescription(description);
        dto.setLeaderId(leaderId);

        return projectManageService.createProject(currentUser,dto);
    }
}
