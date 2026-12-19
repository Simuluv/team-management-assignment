package org.example.hw2;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("org.example.hw2.mapper")
public class Hw2Application {

    public static void main(String[] args) {
        SpringApplication.run(Hw2Application.class, args);
    }

}
/*
06	POST /api/projects	新建项目	201 项目摘要
08	PUT /api/projects/{projectId}	编辑项目	204
09	POST /api/projects/{projectId}/close	确认关闭项目	204
10	POST /api/projects/{projectId}/stages	创建阶段	201 阶段对象
11	PUT /api/stages/{stageId}	编辑阶段	204
12	POST /api/stages/{stageId}/close	确认关闭阶段	204
* */
