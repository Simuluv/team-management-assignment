create table tasks
(
    id          varchar(50)  not null comment '任务id'
        primary key,
    stage_id    varchar(50)  not null comment '所属阶段id',
    name        varchar(40)  not null comment '任务名称',
    description varchar(500) not null comment '任务描述',
    weeks       json         not null comment '任务执行周次',
    constraint fk_tasks_stage
        foreign key (stage_id) references stages (id)
);
create table task_assignees
(
    task_id   varchar(50)   not null comment '任务id',
    person_id varchar(50)   not null comment '办事人id',
    goal      varchar(200)  not null comment '个人任务目标',
    progress  int default 0 not null comment '任务完成进度',
    constraint task_assignees_pk
        primary key (task_id, person_id),
    constraint fk_assignees_person
        foreign key (person_id) references users (id),
    constraint fk_assignees_task
        foreign key (task_id) references tasks (id)
            on delete cascade,
    constraint chk_assignees_progress
        check (progress BETWEEN 0 AND 100)
);


