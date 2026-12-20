package org.example.hw2.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.dto.TaskAssigneeDTO;
import org.example.hw2.dto.TaskCreateDTO;
import org.example.hw2.service.AuthService;
import org.example.hw2.service.TaskService;
import org.example.hw2.vo.TaskVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
            @RequestBody(required = false)
            Map<String, Object> body,
            HttpServletRequest request) {
        CurrentUser user = authService.getCurrentUser(request);
        return taskService.createTask(user, stageId, parseTask(body));
    }
    @PutMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateTask(
            @PathVariable("taskId") String taskId,
            @RequestBody(required = false)
            Map<String, Object> body, HttpServletRequest request) {
        CurrentUser user = authService.getCurrentUser(request);
        taskService.updateTask(user, taskId, parseTask(body));
    }
    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(
            @PathVariable("taskId") String taskId, HttpServletRequest request) {
        CurrentUser user = authService.getCurrentUser(request);
        taskService.deleteTask(user, taskId);
    }
    @PatchMapping("/tasks/{taskId}/assignees/{personId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateProgress(
            @PathVariable("taskId") String taskId,
            @PathVariable("personId") String personId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request) {
        CurrentUser user = authService.getCurrentUser(request);
        Object progress = body == null ? null : body.get("progress");
        taskService.updateProgress(user, taskId, personId, progress);
    }
    private TaskCreateDTO parseTask(Map<String, Object> body) {
        if (body == null) {
            return null;
        }
        TaskCreateDTO dto = new TaskCreateDTO();
        if (body.get("name") instanceof String name) {
            dto.setName(name);
        }
        if (body.get("description") instanceof String description) {
            dto.setDescription(description);
        }
        if (body.get("weeks") instanceof List<?> rawWeeks) {
            List<Integer> weeks = new ArrayList<>();
            for (Object item : rawWeeks) {
                if (item instanceof Integer week) {
                    weeks.add(week);
                }
                else {
                    weeks.add(null);
                }
            }
            dto.setWeeks(weeks);
        }
        if (body.get("assignees") instanceof List<?> rawAssignees) {
            List<TaskAssigneeDTO> assignees = new ArrayList<>();
            for (Object item : rawAssignees) {
                if (!(item instanceof Map<?, ?> map)) {
                    assignees.add(null);
                    continue;
                }
                TaskAssigneeDTO assignee = new TaskAssigneeDTO();
                if (map.get("personId") instanceof String personId) {
                    assignee.setPersonId(personId);
                }
                if (map.get("goal") instanceof String goal) {
                    assignee.setGoal(goal);
                }
                assignees.add(assignee);
            }
            dto.setAssignees(assignees);
        }
        return dto;
    }
}