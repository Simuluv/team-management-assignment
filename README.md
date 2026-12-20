# 团队管理系统 · HW2

管理员和教师可以建立项目、设置阶段和指派学生负责人。阶段负责人可以分配任务、调整办理人并记录进度。关闭阶段或项目后，已保存的数据仍可查看，相关写操作受到限制。

[接口规范与请求示例](./API.md) · [课堂账号](#课堂账号) · [自动化测试](#自动化测试) · [联调与重启验收](#联调与重启验收)

## 运行环境

| 组件 | 版本或要求 |
| --- | --- |
| Java | JDK 21，确保 Maven 使用相同的 JDK |
| 后端 | Spring Boot 4.2.1、MyBatis-Plus 3.5.19 |
| 数据库 | MySQL 8.0，默认端口 3306。自动化业务测试使用 H2 内存库 |
| 构建 | 仓库自带 Maven Wrapper，首次运行需联网下载依赖 |
| 前端 | 浏览器直接访问后端首页，静态文件已放入 [static](./src/main/resources/static/)，无需另行构建 |

以下命令在 Windows PowerShell 中执行。进入包含 [pom.xml](./pom.xml) 的项目根目录，确认 Java、Maven Wrapper 和 MySQL 客户端可用。解压项目时请保留 `.mvn` 目录。

```powershell
java -version
.\mvnw.cmd -v
mysql --version
```

## 从空库初始化

先启动 MySQL 服务。下例使用本地 root 账号建库，按提示输入数据库密码。使用其他账号时，确保它具有相应的建库、建表及初始化权限。

```powershell
mysql --default-character-set=utf8mb4 -h localhost -P 3306 -u root -p
```

进入 `mysql>` 后，先检查是否已存在同名库。

```sql
SHOW DATABASES LIKE 'team_management';
```

**仅在没有同名库的实例上执行以下初始化。** 已有完整库可直接核对结果，避免重复导入。第二份脚本显式指定了 `USE team_management;`，如需保留旧数据并重新演示，请使用独立的 MySQL 实例。

在同一个 MySQL 客户端中逐行执行。四份[数据库脚本](./db/)依次创建用户表、项目和阶段表、任务和指派表，最后写入六个课堂账号。任一步报错时先排查再继续。

```sql
CREATE DATABASE team_management CHARACTER SET utf8mb4;
USE team_management;
SOURCE db/01_users.sql
SOURCE db/02_projects_stages.sql
SOURCE db/03_tasks_assignees.sql
SOURCE db/04_seed_users.sql
SHOW TABLES;
SELECT username, role FROM users ORDER BY username;
EXIT
```

应有 `users`、`projects`、`stages`、`tasks`、`task_assignees` 五张表，用户包括 1 名管理员、2 名教师和 3 名学生。首次登录时项目列表为空是正常现象。

## 配置与启动

[application.yaml](./src/main/resources/application.yaml) 读取以下环境变量。MySQL 的库名固定为 `team_management`，端口为 `3306`。

| 变量 | 默认值 | 用途 |
| --- | --- | --- |
| `DB_HOST` | `localhost` | MySQL 主机名或 IP |
| `DB_USERNAME` | `root` | 有权读写项目库的 MySQL 用户 |
| `DB_PASSWORD` | 无 | 该数据库用户的密码，启动前设置 |

回到 PowerShell，在同一终端设置变量并启动。密码在提示中输入，不写入源码。若用 IDEA 启动，请在运行配置中设置同名环境变量。

```powershell
$env:DB_HOST = 'localhost'
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'MySQL 密码' -AsSecureString)).Password
.\mvnw.cmd spring-boot:run
```

看到 `Started Hw2Application` 后打开 **[http://localhost:8080/](http://localhost:8080/)**。保持终端运行，按 Ctrl+C 停止。请通过后端首页访问页面，直接双击 HTML 文件会影响同源会话。首次访问时，未登录的 `GET /api/auth/me` 返回 `401` 属正常行为。

### 课堂账号

以下为 [种子脚本](./db/04_seed_users.sql) 对应的课堂演示账号，仅用于课程环境。它们与启动时输入的 MySQL 账号相互独立。

| 人员 ID | 姓名 | 角色 | 账号 | 课堂初始密码 |
| --- | --- | --- | --- | --- |
| `admin-1` | 超级管理员 | `admin` | `admin` | `CourseAdmin1!` |
| `teacher-1` | 张老师 | `teacher` | `teacher1` | `CourseTeacher1!` |
| `teacher-2` | 李老师 | `teacher` | `teacher2` | `CourseTeacher2!` |
| `student-1` | 王小明 | `student` | `student1` | `CourseStudent1!` |
| `student-2` | 李小红 | `student` | `student2` | `CourseStudent2!` |
| `student-3` | 陈小刚 | `student` | `student3` | `CourseStudent3!` |

## 实际分工

成员标识采用仓库中的 Git 提交署名。接口编号对应 [API.md](./API.md#接口清单)。

| 成员 | 接口 | 实际工作 |
| --- | --- | --- |
| A · 王恩宇 (SuddenRainbow)| 01–05 | 登录、会话、退出、人员查询、项目列表及可见性判断，用户表与课堂账号初始化 |
| B · 黄洲 (Simuluv)| 06、08–12 | 项目与阶段的创建、编辑、关闭，项目及阶段表、公共任务写权限校验和分支集成 |
| C · 吕逢恩 (on49)| 07、13–16 | 项目详情、任务创建与编辑、删除、多人指派和进度更新，任务与指派表 |

## 自动化测试

在项目根目录运行全部测试。无需先启动网页服务。测试源码位于 [src/test/java/org/example/hw2](./src/test/java/org/example/hw2/)，业务测试通过 MockMvc 发起请求并使用独立的 H2 内存库。

```powershell
.\mvnw.cmd test
```

| 测试类 | 数量 | 接口及重点 |
| --- | ---: | --- |
| AuthTests | 3 | 01–04 登录与退出、会话、错误凭据、人员类型 |
| ProjectListTests | 3 | 05 项目列表、未登录和学生可见性 |
| ProjectStageTests | 15 | 06、08–12 项目与阶段写入、负责人转移、越权、参数校验、资源不存在和冻结 |
| TaskTests | 10 | 07、13–16 详情、任务增删改、进度保留、非法周次、重复指派和冻结 |
| Hw2ApplicationTests | 1 | Spring 应用上下文加载 |

当前版本预期共 32 项，失败、错误、跳过均为 0，最后显示 `BUILD SUCCESS`。详细报告位于 `target/surefire-reports/`。仅复测某个模块时，例如项目和阶段模块，可执行以下命令。

```powershell
.\mvnw.cmd "-Dtest=ProjectStageTests" test
```

## 联调与重启验收

使用上面的 MySQL 配置启动服务。每轮创建名称带时间后缀的新项目，记录本轮项目 ID。后续步骤沿用这份数据，关闭操作不可撤销。按 F12 打开网络面板并筛选 `/api/`。切换角色前退出登录，或使用独立的浏览器配置文件。

登录 admin 后打开人员选择框，检查 `GET /api/people?role=teacher` 与 `GET /api/people?role=student` 分别返回 2 名教师与 3 名学生。若页面隐藏操作或拦截非法值，可使用下方示例，或对照 [API.md](./API.md) 用接口工具携带相应账号的会话 Cookie 发送请求。

| 步骤 | 操作 | 预期结果 |
| --- | --- | --- |
| 1. 会话 | 用错误密码登录，再用 `admin` 正确登录，刷新、退出后访问 `/api/auth/me` | 错误密码返回 `401`，刷新保留登录状态，退出后返回 `401` |
| 2. 项目 | 管理员建项目，指定 `teacher1`。该教师修改项目名和描述，再用 `teacher2` 查看并尝试修改 | 列表和详情显示新内容。第二位教师可以查看，修改返回 `403` |
| 3. 阶段 | `teacher1` 新建阶段，先指定 `student3`，再编辑阶段名并改为 `student1` | 创建人仍是 `teacher1`。此时 `student3` 的项目列表不包含该项目，访问详情返回 `403` |
| 4. 任务 | `student1` 创建任务，勾选 `student1` 和 `student2`，填入不同目标，周次填 `4,5` | 两人初始进度均为 0。`student2` 可读详情，提交进度修改返回 `403` |
| 5. 进度 | `student1` 把自己的完成度改为 65，再分别提交 101 和 12.5 | 两个非法值均返回 `400`，重新查询仍为 65 |
| 6. 改派 | `student1` 编辑任务，保留自己并改目标，移除 `student2`，加入 `student3`，把周次改为 `5,6` | 自己仍为 65，新成员为 0，移除者失去该项目的访问权。提交空名单或重复人员返回 `400`，已有数据完整 |
| 7. 删除 | 在同一阶段创建一个临时任务，先取消删除，再确认删除 | 取消后任务仍在。确认后任务及其指派消失，再操作该任务返回 `404`，第一个任务仍在 |
| 8. 冻结 | `teacher1` 关闭刚才的阶段，再用该账号尝试编辑阶段、创建任务、编辑任务、删除任务、改进度 | 以上写请求均返回 `409`，阶段详情仍可读 |
| 9. 关闭项目 | `teacher1` 再建一个阶段和任务，保持阶段开放，随后关闭项目 | 项目显示已关闭。编辑项目、新建阶段、给第二个阶段添加或修改任务均返回 `409` |
| 10. 重启 | 重启后端，重新登录后查看项目详情 | 项目和阶段状态、任务、改派后的人员及 65% 的进度与重启前一致 |

### 复现页面拦截的请求

在本机项目页面的浏览器控制台执行，使用当前登录会话。第 5 步以 `student1` 登录，从项目详情响应中复制第一个任务的实际 ID。将下面的占位值替换后运行，预期两次均为 `400`。刷新详情确认该学生的进度仍为 65。

```javascript
const taskId = '替换为本轮任务ID'
for (const progress of [101, 12.5]) {
  const response = await fetch('/api/tasks/' + taskId + '/assignees/student-1', {
    method: 'PATCH',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({progress})
  })
  console.log(response.status, await response.text())
}
```

越权测试使用无权操作的账号与合法请求体，预期 `403`。冻结测试使用原本有权限的账号和合法请求体，预期 `409`。可在网络面板记录关闭前的请求，关闭后向同一资源重发。仅操作本轮创建的数据。

### 核对 MySQL 持久化

第 10 步在原终端按 Ctrl+C 停止后端，保留数据库和环境变量，**不要重新执行初始化脚本**。再次运行 `.\mvnw.cmd spring-boot:run`，重新登录 `teacher1`，查看同一项目 ID 的详情。逐项核对：

- 项目为 `closed`，第一阶段为 `closed`，第二阶段仍为 `open`。
- 第一项任务的周次为 5、6，student1 的新目标和 65% 进度保留，student3 为 0%，student2 已移除。
- 临时任务已删除，第二阶段的任务仍在。可读详情，具备相应权限的用户仍无法修改已关闭项目。

H2 测试在进程退出后不保留数据，重启验收需在 MySQL 环境单独完成。
