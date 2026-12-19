create table projects
(
    name        varchar(40)                not null comment '项目名称',
    description varchar(500)               not null comment '项目描述',
    status      varchar(10) default 'open' not null comment '项目状态',
    id          varchar(50)                not null comment '项目ID'
        primary key,
    leader_id   varchar(50)                not null comment '负责教师ID'
)
    comment '项目表';

create table stage
(
    project_id        varchar(50)                not null comment '所属项目，外键',
    id                varchar(50)                not null comment '阶段主键',
    name              varchar(30)                not null comment '阶段名称',
    description       varchar(30)                not null comment '阶段描述',
    student_leader_id varchar(50)                null comment '学生负责人，允许为空',
    created_by        varchar(50)                not null comment '创建人',
    status            varchar(10) default 'open' not null comment '状态'
)
    comment '阶段表';

