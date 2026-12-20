package org.example.hw2.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.TaskCreateDTO;
import org.example.hw2.service.AuthService;
import org.example.hw2.service.TaskService;
import org.example.hw2.vo.TaskVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final AuthService authService;
    @PostMapping("/stages/{stageId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskVO createTask(
            @PathVariable("stageId") String stageId,
            @RequestBody TaskCreateDTO dto,
            HttpServletRequest request) {
        CurrentUser user = authService.getCurrentUser(request);
        return taskService.createTask(user, stageId, dto);
    }
}