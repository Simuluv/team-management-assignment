package org.example.hw2.controller;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.StageCreateDTO;
import org.example.hw2.dto.StageUpdateDTO;
import org.example.hw2.service.StageService;
import org.example.hw2.vo.StageVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StageController {

    private  final StageService stageService;

    @PostMapping("/projects/{projectId}/stages")
    @ResponseStatus(HttpStatus.CREATED)
    public StageVO createStage(@RequestAttribute("currentUser")CurrentUser currentUser,
                               @PathVariable String projectId,
                               @RequestBody StageCreateDTO dto) {
        return stageService.createStage(currentUser, projectId, dto);
    }

    @PutMapping("/stages/{stageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStage(@RequestAttribute("currentUser") CurrentUser currentUser,
                            @PathVariable String stageId,
                            @RequestBody StageUpdateDTO dto) {
        stageService.updateStage(currentUser, stageId, dto);
    }

    @PostMapping("/stages/{stageId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void closeStage(@RequestAttribute("currentUser") CurrentUser currentUser,
                           @PathVariable String stageId) {
        stageService.closeStage(currentUser, stageId);
    }
}
