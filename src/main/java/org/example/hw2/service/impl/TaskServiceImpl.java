package org.example.hw2.service.impl;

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
        StageAccessService stageAccessService =
                stageAccessServiceProvider.getIfAvailable();
        if (stageAccessService == null) {
            throw new BusinessException(500, "阶段权限服务尚未就绪");
        }
        stageAccessService.requireTaskWrite(user, stageId);
        if (dto == null) {
            throw new BusinessException(400, "任务信息不能为空");
        }
        String name=dto.getName();
        if(name==null||name.isBlank()){
            throw new BusinessException(400,"任务名称不能为空");
        }
        name=name.strip();
        if(name.length()>40){
            throw new BusinessException(400,"任务名称不能超过40个字符");
        }
        String description = dto.getDescription();
        if(description==null||description.length()>500)
        {
            throw new BusinessException(400,"任务描述不能为null且长度不能超过500个字符");
        }
        List<Integer> weeks = dto.getWeeks();

        Set<Integer> weekSet=new HashSet<>();
        if (weeks == null || weeks.isEmpty()) {
            throw new BusinessException(400, "任务周次不能为空");
        }
        for (Integer week : weeks) {
            if (week == null || week < 1 || week > 53) {
                throw new BusinessException(400, "任务周次必须在1到53之间");
            }
            if(!weekSet.add(week)){
                throw new BusinessException(400, "任务周次不能重复");
            }
        }
        List<Integer> sortedWeeks =new ArrayList<>(weeks);
        Collections.sort(sortedWeeks);
        List<TaskAssigneeDTO> assignees=dto.getAssignees();
        if(assignees==null||assignees.isEmpty())
        {
            throw new BusinessException(400,"办事人列表不能为空");
        }
        Set<String> personIdSet=new HashSet<>();
        List<TaskAssigneeVO> assigneeVOList=new ArrayList<>();
        for(TaskAssigneeDTO assignee:assignees)
        {
            if(assignee==null)
            {
                throw new BusinessException(400,"办事人信息不能为空");
            }
            String personId=assignee.getPersonId();
            if(personId==null||personId.isBlank())
            {
                throw new BusinessException(400,"办事人ID不能为空");
            }
            String goal=assignee.getGoal();
            if(goal==null||goal.length()>200){
                throw new BusinessException(400,"个人目标不能为null且长度不能超过200个字符");
            }
            PersonVO person = peopleService.requirePerson(personId, "student");
            if (!personIdSet.add(person.id())) {
                throw new BusinessException(400, "办事人不能重复");
            }
            TaskAssigneeVO assigneeVO = new TaskAssigneeVO();
            assigneeVO.setPerson(person);
            assigneeVO.setGoal(goal);
            assigneeVO.setProgress(0);
            assigneeVOList.add(assigneeVO);
        }
        String taskId=UUID.randomUUID().toString();
        Task task=new Task();
        task.setId(taskId);
        task.setStageId(stageId);
        task.setName(name);
        task.setDescription(description);
        String weeksJson=objectMapper.writeValueAsString(sortedWeeks);
        task.setWeeks(weeksJson);
        int result=taskMapper.insert(task);
        if(result!=1){
            throw new BusinessException(500,"创建任务失败");
        }
        for(TaskAssigneeVO assigneeVO:assigneeVOList){
            TaskAssignee taskAssignee=new TaskAssignee();
            taskAssignee.setTaskId(taskId);
            taskAssignee.setPersonId(assigneeVO.getPerson().id());
            taskAssignee.setGoal(assigneeVO.getGoal());
            taskAssignee.setProgress(0);
            int count=taskAssigneeMapper.insert(taskAssignee);
            if(count!=1){
                throw new BusinessException(500,"任务指派失败");
            }
        }
        TaskVO taskVO = new TaskVO();
        taskVO.setId(taskId);
        taskVO.setName(name);
        taskVO.setDescription(description);
        taskVO.setWeeks(sortedWeeks);
        taskVO.setAssignees(assigneeVOList);
        return taskVO;
    }

}
