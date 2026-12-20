package org.example.hw2.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.entity.Project;
import org.example.hw2.entity.Stage;
import org.example.hw2.entity.Task;
import org.example.hw2.entity.TaskAssignee;
import org.example.hw2.entity.User;
import org.example.hw2.mapper.ProjectMapper;
import org.example.hw2.mapper.StageMapper;
import org.example.hw2.mapper.TaskMapper;
import org.example.hw2.mapper.TaskAssigneeMapper;
import org.example.hw2.mapper.UserMapper;
import org.example.hw2.service.ProjectDetailService;
import org.example.hw2.vo.ProjectDetailVO;
import org.example.hw2.vo.StageDetailVO;
import org.example.hw2.vo.TaskAssigneeVO;
import org.example.hw2.vo.TaskVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ProjectDetailServiceImpl implements ProjectDetailService {
    private final ProjectMapper projectMapper;
    private final StageMapper stageMapper;
    private final TaskMapper taskMapper;
    private final TaskAssigneeMapper taskAssigneeMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    @Override
    @Transactional(readOnly = true)
    public ProjectDetailVO getProjectDetail(
            CurrentUser user,
            String projectId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(404, "项目不存在");
        }
        List<Stage> stages = stageMapper.selectList(Wrappers.<Stage>lambdaQuery().eq(Stage::getProjectId, project.getId()).orderByAsc(Stage::getId));
        List<String> stageIds = stages.stream().map(Stage::getId).toList();
        List<Task> tasks = new ArrayList<>();
        if (!stageIds.isEmpty()) {
            tasks = taskMapper.selectList(
                    Wrappers.<Task>lambdaQuery().in(Task::getStageId, stageIds).orderByAsc(Task::getId));
        }
        List<String> taskIds = tasks.stream().map(Task::getId).toList();
        List<TaskAssignee> assignees = new ArrayList<>();
        if (!taskIds.isEmpty()) {
            assignees = taskAssigneeMapper.selectList(
                    Wrappers.<TaskAssignee>lambdaQuery().in(TaskAssignee::getTaskId, taskIds).orderByAsc(TaskAssignee::getPersonId));
        }
        checkProjectAccess(user, stages, assignees);
        Set<String> personIds = new HashSet<>();
        personIds.add(project.getLeaderId());
        for (Stage stage : stages) {
            personIds.add(stage.getCreatedBy());
            if (stage.getStudentLeaderId() != null) {
                personIds.add(stage.getStudentLeaderId());
            }
        }
        for (TaskAssignee assignee : assignees) {
            personIds.add(assignee.getPersonId());
        }
        List<User> users = userMapper.selectList(
                Wrappers.<User>lambdaQuery().select(User::getId, User::getName).in(User::getId, personIds)
        );
        Map<String, PersonVO> personMap = new HashMap<>();
        for (User person : users) {
            personMap.put(person.getId(), new PersonVO(person.getId(), person.getName()));
        }
        Map<String, List<TaskAssigneeVO>> assigneeMap = new HashMap<>();
        for (TaskAssignee assignee : assignees) {
            TaskAssigneeVO vo = new TaskAssigneeVO();
            vo.setPerson(personMap.get(assignee.getPersonId()));
            vo.setGoal(assignee.getGoal());
            vo.setProgress(assignee.getProgress());
            assigneeMap.computeIfAbsent(assignee.getTaskId(), key -> new ArrayList<>()).add(vo);
        }
        Map<String, List<TaskVO>> taskMap = new HashMap<>();
        for (Task task : tasks) {
            TaskVO taskVO = new TaskVO();
            taskVO.setId(task.getId());
            taskVO.setName(task.getName());
            taskVO.setDescription(task.getDescription());
            String json = task.getWeeks().strip();
            if (json.startsWith("\"")) {
                json = objectMapper.readValue(json, String.class);
            }
            Integer[] weekArray = objectMapper.readValue(json, Integer[].class
            );
            List<Integer> weeks = new ArrayList<>(Arrays.asList(weekArray));
            Collections.sort(weeks);
            taskVO.setWeeks(weeks);
            taskVO.setAssignees(assigneeMap.getOrDefault(task.getId(), List.of()));
            taskMap.computeIfAbsent(task.getStageId(), key -> new ArrayList<>()).add(taskVO);
        }
        List<StageDetailVO> stageVOList = new ArrayList<>();
        for (Stage stage : stages) {
            StageDetailVO stageVO = new StageDetailVO();
            stageVO.setId(stage.getId());
            stageVO.setName(stage.getName());
            stageVO.setDescription(stage.getDescription());
            stageVO.setStatus(stage.getStatus());
            stageVO.setStudentLeader(personMap.get(stage.getStudentLeaderId()));
            stageVO.setCreatedBy(personMap.get(stage.getCreatedBy()));
            stageVO.setTasks(taskMap.getOrDefault(stage.getId(), List.of()));
            stageVOList.add(stageVO);
        }
        ProjectDetailVO result = new ProjectDetailVO();
        result.setId(project.getId());
        result.setName(project.getName());
        result.setDescription(project.getDescription());
        result.setStatus(project.getStatus());
        result.setLeader(personMap.get(project.getLeaderId()));
        result.setStages(stageVOList);
        return result;
    }
    private void checkProjectAccess(
            CurrentUser user,
            List<Stage> stages,
            List<TaskAssignee> assignees) {

        // 管理员和教师可以查看所有项目
        if ("admin".equals(user.role()) ||
                "teacher".equals(user.role())) {
            return;
        }

        if (!"student".equals(user.role())) {
            throw new BusinessException(403, "无权查看该项目");
        }

        // 学生是某个阶段的负责人
        for (Stage stage : stages) {

            if (Objects.equals(
                    user.id(),
                    stage.getStudentLeaderId())) {
                return;
            }
        }

        // 学生是某个任务的办事人
        for (TaskAssignee assignee : assignees) {

            if (Objects.equals(
                    user.id(),
                    assignee.getPersonId())) {
                return;
            }
        }

        throw new BusinessException(403, "无权查看该项目");
    }
}