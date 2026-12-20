package org.example.hw2.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.dto.TaskAssigneeDTO;
import org.example.hw2.dto.TaskCreateDTO;
import org.example.hw2.entity.Task;
import org.example.hw2.entity.TaskAssignee;
import org.example.hw2.mapper.TaskAssigneeMapper;
import org.example.hw2.mapper.TaskMapper;
import org.example.hw2.service.PeopleService;
import org.example.hw2.service.StageAccessService;
import org.example.hw2.service.TaskService;
import org.example.hw2.vo.TaskAssigneeVO;
import org.example.hw2.vo.TaskVO;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {
    private final TaskMapper taskMapper;
    private final TaskAssigneeMapper taskAssigneeMapper;
    private final PeopleService peopleService;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<StageAccessService> stageAccessServiceProvider;
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskVO createTask(CurrentUser user, String stageId, TaskCreateDTO dto) {
        requireTaskWrite(user, stageId);
        TaskVO taskVO = validateTask(dto);
        String taskId = UUID.randomUUID().toString();
        Task task = new Task();
        task.setId(taskId);
        task.setStageId(stageId);
        task.setName(taskVO.getName());
        task.setDescription(taskVO.getDescription());
        String weeksJson = objectMapper.writeValueAsString(taskVO.getWeeks());
        task.setWeeks(weeksJson);
        int result = taskMapper.insert(task);
        if (result != 1) {
            throw new BusinessException(500, "创建任务失败");
        }
        for (TaskAssigneeVO vo : taskVO.getAssignees()) {
            TaskAssignee assignee = new TaskAssignee();
            assignee.setTaskId(taskId);
            assignee.setPersonId(vo.getPerson().id());
            assignee.setGoal(vo.getGoal());
            assignee.setProgress(0);
            int count = taskAssigneeMapper.insert(assignee);
            if (count != 1) {
                throw new BusinessException(500, "任务指派失败");
            }
        }
        taskVO.setId(taskId);
        return taskVO;
    }
    private void requireTaskWrite(CurrentUser user, String stageId) {
        StageAccessService accessService =
                stageAccessServiceProvider.getIfAvailable();

        if (accessService == null) {
            throw new BusinessException(500, "阶段权限服务尚未就绪");
        }

        accessService.requireTaskWrite(user, stageId);
    }
    private Task requireTask(String taskId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(404, "任务不存在");
        }
        return task;
    }
    private Task lockTask(String taskId) {
        Task task = taskMapper.selectOne(
                Wrappers.<Task>lambdaQuery().eq(Task::getId, taskId).last("FOR UPDATE"));
        if (task == null) {
            throw new BusinessException(404, "任务不存在");
        }
        return task;
    }
    private TaskVO validateTask(TaskCreateDTO dto) {
        if (dto == null) {
            throw new BusinessException(400, "任务信息不能为空");
        }
        String name = dto.getName();
        if (name == null || name.isBlank()) {
            throw new BusinessException(400, "任务名称不能为空");
        }
        name = name.strip();
        if (name.codePointCount(0, name.length()) > 40) {
            throw new BusinessException(
                    400,
                    "任务名称不能超过40个字符"
            );
        }
        String description = dto.getDescription();
        if (description == null || description.codePointCount(0, description.length()) > 500) {
            throw new BusinessException(400, "任务描述不能为null且不能超过500个字符");
        }
        List<Integer> weeks = dto.getWeeks();
        if (weeks == null || weeks.isEmpty()) {
            throw new BusinessException(400, "任务周次不能为空");
        }
        Set<Integer> weekSet = new HashSet<>();
        for (Integer week : weeks) {
            if (week == null || week < 1 || week > 53) {
                throw new BusinessException(400, "任务周次必须在1到53之间");
            }
            if (!weekSet.add(week)) {
                throw new BusinessException(400, "任务周次不能重复");
            }
        }
        List<Integer> sortedWeeks = new ArrayList<>(weeks);
        Collections.sort(sortedWeeks);
        List<TaskAssigneeDTO> assignees = dto.getAssignees();
        if (assignees == null || assignees.isEmpty()) {
            throw new BusinessException(
                    400,
                    "办事人列表不能为空"
            );
        }
        Set<String> personIdSet = new HashSet<>();
        List<TaskAssigneeVO> assigneeVOList = new ArrayList<>();
        for (TaskAssigneeDTO assignee : assignees) {

            if (assignee == null) {
                throw new BusinessException(400, "办事人信息不能为空");
            }
            String personId = assignee.getPersonId();
            if (personId == null || personId.isBlank()) {
                throw new BusinessException(400, "办事人ID不能为空");
            }
            String goal = assignee.getGoal();
            if (goal == null || goal.codePointCount(0, goal.length()) > 200) {
                throw new BusinessException(400, "个人目标不能为null且不能超过200个字符");
            }
            PersonVO person = peopleService.requirePerson(personId, "student");
            if (!personIdSet.add(person.id())) {
                throw new BusinessException(400, "办事人不能重复");
            }
            TaskAssigneeVO vo = new TaskAssigneeVO();
            vo.setPerson(person);
            vo.setGoal(goal);
            vo.setProgress(0);
            assigneeVOList.add(vo);
        }
        TaskVO taskVO = new TaskVO();
        taskVO.setName(name);
        taskVO.setDescription(description);
        taskVO.setWeeks(sortedWeeks);
        taskVO.setAssignees(assigneeVOList);
        return taskVO;
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTask(CurrentUser user, String taskId, TaskCreateDTO dto) {
        Task existingTask = requireTask(taskId);
        requireTaskWrite(user, existingTask.getStageId());
        Task task = lockTask(taskId);
        TaskVO taskVO = validateTask(dto);
        task.setName(taskVO.getName());
        task.setDescription(taskVO.getDescription());
        task.setWeeks(objectMapper.writeValueAsString(taskVO.getWeeks()));
        taskMapper.updateById(task);
        List<TaskAssignee> oldAssignees = taskAssigneeMapper.selectList(Wrappers.<TaskAssignee>lambdaQuery().eq(TaskAssignee::getTaskId, taskId).last("FOR UPDATE"));
        Map<String, TaskAssignee> oldMap = new HashMap<>();
        for (TaskAssignee old : oldAssignees) {
            oldMap.put(old.getPersonId(), old);
        }
        for (TaskAssigneeVO vo : taskVO.getAssignees()) {
            String personId = vo.getPerson().id();
            TaskAssignee old = oldMap.remove(personId);
            if (old != null) {
                taskAssigneeMapper.update(null, Wrappers.<TaskAssignee>lambdaUpdate().eq(TaskAssignee::getTaskId, taskId).eq(TaskAssignee::getPersonId, personId).set(TaskAssignee::getGoal, vo.getGoal()));
            } else {
                TaskAssignee newAssignee = new TaskAssignee();
                newAssignee.setTaskId(taskId);
                newAssignee.setPersonId(personId);
                newAssignee.setGoal(vo.getGoal());
                newAssignee.setProgress(0);
                int result = taskAssigneeMapper.insert(newAssignee);
                if (result != 1) {
                    throw new BusinessException(500, "新增任务指派失败");
                }
            }
        }
        for (String personId : oldMap.keySet()) {
            int result = taskAssigneeMapper.delete(Wrappers.<TaskAssignee>lambdaQuery().eq(TaskAssignee::getTaskId, taskId).eq(TaskAssignee::getPersonId, personId));
            if (result != 1) {
                throw new BusinessException(500, "移除任务指派失败");
            }
        }
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTask(CurrentUser user, String taskId) {
        Task task = requireTask(taskId);
        requireTaskWrite(user, task.getStageId());
        lockTask(taskId);
        int result = taskMapper.deleteById(taskId);
        if (result != 1) {
            throw new BusinessException(500, "删除任务失败");
        }
    }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProgress(CurrentUser user, String taskId, String personId, Object progress) {
        Task task = requireTask(taskId);
        TaskAssignee assignee = taskAssigneeMapper.selectOne(
                Wrappers.<TaskAssignee>lambdaQuery()
                        .eq(TaskAssignee::getTaskId, taskId)
                        .eq(TaskAssignee::getPersonId, personId)
        );
        if (assignee == null) {
            throw new BusinessException(404, "任务指派记录不存在");
        }
        requireTaskWrite(user, task.getStageId());
        lockTask(taskId);
        TaskAssignee current = taskAssigneeMapper.selectOne(
                Wrappers.<TaskAssignee>lambdaQuery()
                        .eq(TaskAssignee::getTaskId, taskId)
                        .eq(TaskAssignee::getPersonId, personId)
                        .last("FOR UPDATE")
        );
        if (current == null) {
            throw new BusinessException(404, "任务指派记录不存在");
        }
        if (!(progress instanceof Integer value)) {
            throw new BusinessException(400, "任务进度必须是整数");
        }
        if (value < 0 || value > 100) {
            throw new BusinessException(400, "任务进度必须在0到100之间");
        }
        if (Objects.equals(current.getProgress(), value)) {
            return;
        }
        int result = taskAssigneeMapper.update(
                null,
                Wrappers.<TaskAssignee>lambdaUpdate()
                        .eq(TaskAssignee::getTaskId, taskId)
                        .eq(TaskAssignee::getPersonId, personId)
                        .set(TaskAssignee::getProgress, value)
        );
        if (result != 1) {
            throw new BusinessException(500, "修改任务进度失败");
        }
    }
}
