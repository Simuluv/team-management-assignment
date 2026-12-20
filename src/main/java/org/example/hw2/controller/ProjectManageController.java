package org.example.hw2.controller;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.ProjectCreateDTO;
import org.example.hw2.dto.ProjectUpdateDTO;
import org.example.hw2.service.ProjectManageService;
import org.example.hw2.vo.ProjectSummaryVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectManageController {
    private final ProjectManageService projectManageService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectSummaryVO createProject(@RequestAttribute("currentUser") CurrentUser currentUser,
                                          @RequestBody ProjectCreateDTO dto) {

        return projectManageService.createProject(currentUser,dto);
    }

    @PutMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateProject(@RequestAttribute("currentUser") CurrentUser currentUser,
                              @PathVariable String projectId,
                              @RequestBody ProjectUpdateDTO dto) {

        projectManageService.updateProject(currentUser, projectId, dto);
    }

    @PostMapping("/{projectId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void closeProject(@RequestAttribute("currentUser") CurrentUser currentUser,
                             @PathVariable String projectId) {
        projectManageService.closeProject(currentUser, projectId);
    }
}
