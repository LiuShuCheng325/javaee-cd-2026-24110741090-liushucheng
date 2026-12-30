# 实验室设备借用管理系统（lab-equipment）

> Java EE 课程设计 · 2026 · 软件工程专业  
> 仓库规范名：`javaee-cd-2026-24110741090-liushucheng`

[![build](https://github.com/LiuShuCheng325/javaee-cd-2026-24110741090-liushucheng/actions/workflows/build.yml/badge.svg)](https://github.com/LiuShuCheng325/javaee-cd-2026-24110741090-liushucheng/actions/workflows/build.yml)

| 项目 | 内容 |
|---|---|
| 作者 | 刘书成 |
| 学号 | 24110741090 |
| 班级 | 2024 级软件工程 2 班 |
| 年份 | 2026 |
| 仓库地址 | https://github.com/LiuShuCheng325/javaee-cd-2026-24110741090-liushucheng |
| 版本 | v1.0-SNAPSHOT |
| 部署包 | `lab_equipment.war`（由 `pom.xml` 的 `<finalName>lab_equipment</finalName>` 与 GitHub Actions 共同保证） |
| 访问根路径 | `http://localhost:8080/lab_equipment` |

---

## 一、项目简介

面向高校实验室的设备全生命周期借用管理系统，覆盖 **设备台账、借用申请、审批流转、归还验收、逾期提醒、报修工单、站内通知** 等业务主线，区分 **普通学生** 与 **管理员** 两类角色。项目采用经典 Java Web 三层架构（Servlet + Service + DAO），不依赖 Spring 等重型框架，便于教学演示与代码阅读。

## 二、核心功能

| 模块 | 普通学生 | 管理员 |
|---|---|---|
| 登录 / 注册 / 注销 | 注册、登录、注销，Session 会话管理 | 同左 |
| 设备台账 | 分页浏览、按类别/关键字检索、查看详情 | 新增、编辑、删除、图片上传 |
| 借用申请 | 提交借用申请、查看本人记录 | 查看全部借用记录 |
| 审批流转 | — | 审批通过 / 驳回，审批通过即时扣减库存 |
| 归还验收 | 归还本人设备并登记归还状况（完好 / 损坏 / 丢失） | 代归还任意在借记录、查看逾期台账 |
| 逾期管理 | 查看本人逾期记录 | 逾期台账、一键催还（同一记录每日限催一次） |
| 报修工单 | 提交报修申请、查看本人报修进度 | 处理报修（处理中 / 已完成 / 已报废），联动设备状态 |
| 站内提醒 | 即将到期、逾期、审批结果、系统通知，未读计数 | 同左 |
| 数据看板 | 个人借用统计与在借设备卡片 | 设备总数、库存、借用趋势、设备类别分布等 |
| 数据导出 | 本人借用记录、设备清单 CSV | 全部借用记录、逾期台账、借用趋势、类别分布 CSV（UTF-8 带 BOM，Excel 可直接打开） |
| 用户管理 | — | 用户分页查询、编辑、删除 |

## 三、技术栈

| 层次 | 技术选型 |
|---|---|
| 视图层 | JSP 3.1 + JSTL 3.0 + EL + 原生 CSS / JavaScript |
| 控制层 | Servlet 6.0（Jakarta EE 10，`jakarta.servlet.*`） |
| 业务层 | 普通 Java 类（Service 接口 + ServiceImpl 实现） |
| 持久层 | JDBC `PreparedStatement` + Apache Commons DbUtils 1.7 + Druid 1.2.16 连接池 |
| 数据库 | MySQL 8.x，InnoDB，utf8mb4 |
| 构建工具 | Apache Maven 3.9.x，打包方式 `war`（`finalName=lab_equipment`） |
| 持续集成 | GitHub Actions（`.github/workflows/build.yml`） |
| 运行环境 | JDK 24 + Apache Tomcat 11.x |

> 说明：运行与编译版本必须对齐。`pom.xml` 启用了 `--enable-preview`，编译与运行需使用同一 JDK 主版本（24）；项目使用 `jakarta.servlet.*`，需部署在 Tomcat 10+（实测 11.0.20）。详细环境配置与排错见 [配置说明.md](配置说明.md)。

## 四、仓库结构

```
javaee-cd-2026-24110741090-liushucheng/
├── README.md                       # 项目总览、快速开始与提交规范（本文件）
├── AI_LOG.md                       # AI 辅助开发日志（建议 → 审查 → 采纳/拒绝 → 验证）
├── 配置说明.md                      # 环境、依赖、部署、排错、安全配置详解
├── pom.xml                         # Maven 构建配置（finalName=lab_equipment）
├── .github/workflows/build.yml     # GitHub Actions：构建并校验 lab_equipment.war
├── docs/
│   ├── 需求文档.md                  # 角色、功能需求、业务规则、非功能需求、验收场景
│   ├── 架构与数据库文档.md           # 分层架构、功能模块设计（Mermaid）、数据字典、状态字典
│   ├── 权限控制检查表.md             # 全部 JSP 与接口的权限控制逐项检查结果
│   ├── 部署验证材料.md               # 实验七留档 + 中期演示素材：访问日志、Druid 连接池、审批录屏分镜、催还触发条件、报修测试用例、2026-12-30 实测记录
│   └── evidence/
│       ├── exp7/                   # 实验七运行期证据：构建校验、Tomcat 启动日志、访问日志、连接池查询、采集说明
│       └── demo/                   # 中期演示实测证据：审批/归还 SQL 核对、催还二次被拒截图、报修状态矩阵
├── 答辩材料/
│   ├── 答辩PPT/实验室设备借用管理系统-答辩PPT.pptx   # 答辩演示文稿（8 页）
│   ├── 演示脚本.docx                 # 10 分钟答辩流程与系统演示脚本
│   ├── 答辩演讲稿.docx               # 逐页照读稿、60 秒极简版与数字小抄
│   └── AI使用情况说明.docx           # AI 使用范围、边界、采纳/拒绝案例与诚实声明
├── sql/
│   ├── lab_equipment.sql           # 数据库全量初始化脚本（建库建表 + 演示数据）
│   └── upgrade_v2.sql              # 增量升级脚本（幂等，可重复执行）
├── src/main/java/com/lab/
│   ├── servlet/                    # 控制层：按业务域划分子包
│   ├── service/                    # 业务层：接口 + impl 实现
│   ├── dao/                        # 持久层：接口 + impl 实现
│   ├── entity/                     # 实体与统计模型
│   ├── filter/                     # 编码过滤器、登录与页面权限拦截过滤器
│   ├── listener/                   # 逾期与到期扫描监听器（启动全量扫描 + 定时扫描）
│   ├── exception/                  # 业务异常、数据访问异常
│   └── util/                       # DBUtil（Druid 连接池）、SHA256Util、UploadUtil 等
├── src/main/resources/
│   └── db.properties               # 数据库连接与 Druid 连接池配置
├── src/main/webapp/
│   ├── admin/ borrow/ equipment/ notice/ repair/   # 各业务域 JSP 页面
│   ├── common/                     # 公共布局与片段：layout-top/bottom、css、sidebar、navbar、footer、pager
│   ├── css/ js/ error/ upload/     # 静态资源、错误页、上传目录
│   └── WEB-INF/web.xml             # 编码过滤器、欢迎页、错误页、Session 配置
└── 实验一 ~ 实验八 *.docx           # 课程实验报告（8 份全部入库，索引见第七节）
```

## 五、快速开始

### 5.1 环境要求

| 组件 | 版本要求 | 实测版本 |
|---|---|---|
| JDK | 24（必须，与 `pom.xml` 一致） | 24 |
| Apache Maven | 3.6+ | 3.9.14 |
| Apache Tomcat | 11.x（必须，支持 `jakarta.servlet` 6.0） | 11.0.20 |
| MySQL Server | 8.0+ | 8.0.46 |

### 5.2 初始化数据库

```bash
# 全量初始化（会先 DROP 再 CREATE，并写入演示数据）
mysql -uroot -p < sql/lab_equipment.sql

# 若数据库已在运行旧版结构，可执行幂等增量脚本
mysql -uroot -p lab_equipment < sql/upgrade_v2.sql
```

### 5.3 修改数据库连接与连接池参数

编辑 `src/main/resources/db.properties`，将用户名、密码改为本机 MySQL 配置；`druid.*` 为连接池参数，可按需调整或省略（使用 `DBUtil` 默认值）：

```properties
jdbc.driver=com.mysql.cj.jdbc.Driver
jdbc.url=jdbc:mysql://127.0.0.1:3306/lab_equipment?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
jdbc.username=root
jdbc.password=你的数据库密码

# Druid 连接池参数（默认 initialSize=2, minIdle=2, maxActive=10, maxWait=5000ms）
druid.initialSize=2
druid.minIdle=2
druid.maxActive=10
druid.maxWait=5000
```

也支持通过 JVM 系统属性临时覆盖（优先级高于 `db.properties`）：`-Dlab.db.url=...`、`-Dlab.db.username=...`、`-Dlab.db.password=...`，连接池参数对应 `-Dlab.db.pool.initialSize`、`-Dlab.db.pool.minIdle`、`-Dlab.db.pool.maxActive`、`-Dlab.db.pool.maxWait`。

### 5.4 构建与部署

```bash
# 1. 打包：pom.xml 中 <finalName>lab_equipment</finalName> 决定产物名称
mvn clean package -DskipTests
ls -lh target/lab_equipment.war

# 2. 校验 WAR 内容（应包含 web.xml、LoginServlet.class、druid-*.jar、mysql-connector-j-*.jar）
unzip -l target/lab_equipment.war | grep -E "WEB-INF/web.xml|LoginServlet.class|druid-|mysql-connector-j-"

# 3. 拷贝 WAR 到 Tomcat（先停 Tomcat，并清理旧的部署目录与 work 缓存）
cp target/lab_equipment.war "$TOMCAT_HOME/webapps/"

# 4. 启动 Tomcat 后访问
# http://localhost:8080/lab_equipment/login.jsp
```

**与部署包名称的同步保障**：

| 位置 | 取值 / 行为 |
|---|---|
| `pom.xml` | `<finalName>lab_equipment</finalName>`，`packaging=war` → 产物 `target/lab_equipment.war` |
| `.github/workflows/build.yml` | 每次 push / PR 自动执行 `mvn -B -ntp clean package -DskipTests`，校验 `target/lab_equipment.war` 存在且包含 `WEB-INF/web.xml`、`LoginServlet.class`、`druid-*.jar`、`mysql-connector-j-*.jar`，并上传 artifact `lab_equipment.war` |
| `README.md` | 部署包名称、部署命令均为 `lab_equipment.war`，HTTP 上下文路径为 `/lab_equipment` |
| `配置说明.md` | 第十节与附录 B 的拷贝命令、访问地址与上述保持一致 |

Windows 下的完整命令（含清理、启停、日志查看）见 [配置说明.md](配置说明.md) 第十节与附录 B；实验七所需的 Tomcat 访问日志与连接池留档方法见 [docs/部署验证材料.md](docs/部署验证材料.md)。

### 5.5 演示账号

演示账号密码均为 `123456`（数据库中存储其 **SHA-256** 摘要 `8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92`）。

| 角色 | 用户名 | 密码 | 姓名 |
|---|---|---|---|
| 管理员 | `admin` | `123456` | 系统管理员 |
| 学生 | `student` | `123456` | 张三 |
| 学生 | `2024001` | `123456` | 李四 |
| 学生 | `2024002` | `123456` | 王五 |

### 5.6 定时任务（逾期扫描）的启动方式

逾期扫描**不需要额外安装 cron / Quartz / 独立进程**，由应用内的 `OverdueScanListener`（`@WebListener`，`src/main/java/com/lab/listener/OverdueScanListener.java`）随 Web 应用自动启动：

| 时机 | 行为 | 日志关键字 |
|---|---|---|
| Tomcat 启动 / 应用重新部署 | `contextInitialized` 立即执行一次 `scanAll()`（先扫逾期，再扫 3 天内即将到期） | `[逾期扫描] 启动扫描完成，本次新标记逾期 N 条`、`[逾期扫描] 定时任务已启动，每 30 分钟执行一次` |
| 应用运行期间 | 单线程守护线程 `lab-overdue-scanner` 每 30 分钟执行一次 `scanAll()` | `[逾期扫描] 定时扫描完成，本次新标记逾期 N 条` |
| 管理员打开逾期台账 | `GET /borrow?action=overdue` 先执行一次 `scanOverdue()` | 页面列表即时反映最新逾期 |
| 停止应用 | `contextDestroyed` 调用 `shutdownNow()` 停止线程 | `[逾期扫描] 定时任务已停止` |

- **手动触发**：重启 Tomcat，或以管理员身份访问 `/borrow?action=overdue`；无需登录服务器执行脚本。
- **修改扫描间隔**：调整 `OverdueScanListener.SCAN_INTERVAL_MINUTES`（默认 30）后重新打包部署。
- **并发与限制**：扫描事务内逐条 `SELECT ... FOR UPDATE` 复核状态，并按「同一借用记录 + 同一提醒类型 + 当日」去重；单实例内有效，多实例部署时各实例都会扫描但不会重复写通知。

### 5.7 常见错误排查指引

| 现象 | 可能原因 | 处理方式 |
|---|---|---|
| 访问 `http://localhost:8080/login.jsp` 返回 404 | 项目按 WAR 部署，上下文路径是 `/lab_equipment` | 访问 `http://localhost:8080/lab_equipment/login.jsp`；确认 `webapps/` 下是 `lab_equipment.war` 而不是旧改名包 |
| 启动报 `ClassNotFoundException: jakarta.servlet.*` 或 `NoSuchMethodError` | 使用了 Tomcat 9/10，或 `WEB-INF/lib` 混入手工旧 jar | 使用 Tomcat 11.x；清理 `webapps/lab_equipment` 与 `work/Catalina/localhost/lab_equipment` 后重新部署；依赖统一由 `mvn clean package` 打包 |
| `UnsupportedClassVersionError` 或 `--enable-preview` 相关报错 | 运行 JDK 与编译 JDK 不一致 | 编译与运行统一为 JDK 24（`java -version` 与 `pom.xml` 对齐） |
| 页面 500：`Unknown database 'lab_equipment'` | 未初始化数据库 | 执行 `mysql -uroot -p < sql/lab_equipment.sql` |
| 页面 500：`Access denied for user` / `Communications link failure` | `db.properties` 账号口令错误、MySQL 未启动或端口不符 | 修改 `src/main/resources/db.properties` 或启动加 `-Dlab.db.password=...`；确认 3306 监听；MySQL 8 提示 `Public Key Retrieval is not allowed` 时在 JDBC URL 追加 `allowPublicKeyRetrieval=true&useSSL=false` |
| 页面 500 或连接等待超时 | 连接池耗尽、慢查询，或连接池参数过小 | 查看 `catalina` 日志与 `SHOW PROCESSLIST`；按需调大 `druid.maxActive` / `druid.maxWait`；验证方法见 `docs/部署验证材料.md` 3.2 节 |
| 中文乱码 | 请求/响应编码未统一 | 确认 `web.xml` 中 `EncodingFilter` 生效、JSP 为 UTF-8、JDBC URL 含 `characterEncoding=utf-8` |
| 启动报端口占用 `Address already in use: 8080` | 已有 Tomcat 或其他服务占用 8080 | 用 `netstat -ano` 查 8080 对应 PID 并停止旧 Tomcat，或修改 `conf/server.xml` 端口 |
| 页面报 `The function or attribute 'test' is not valid` | `WEB-INF/lib` 中同时存在 JSTL 2.0 与 3.0 的 jar | 不要手工往 `WEB-INF/lib` 拷 jar，重新执行 `mvn clean package`（`pom.xml` 仅保留 JSTL 3.0） |
| 学生访问 `/admin/list.jsp`、`/borrow/overdue.jsp` 等返回 403 | 权限拦截生效，属于预期行为 | 使用管理员账号登录；详见 `docs/权限控制检查表.md` |
| 登录提示用户名或密码错误 | 未初始化演示数据或大小写不符 | 执行 `sql/lab_equipment.sql` 重置演示数据；演示账号见 5.5 节，密码为登录页底部提示的 6 位数字 |

## 六、核心业务规则摘要

1. **库存口径**：`available = stock − Σ(quantity WHERE status IN (1, 4))`。提交申请不扣库存，管理员审批通过时在事务中扣减，归还时恢复且不超过总库存。
2. **借用状态机**：`0 待审批 → 1 已通过(借用中) → 3 已归还`；`0 → 2 已驳回`；`1 → 4 已逾期`（由逾期扫描自动推进）。仅 `1 / 4` 状态可归还，仅 `1 / 4` 状态可催还。
3. **借用校验**：借用数量 > 0；预计归还时间晚于借用时间；单次借用时长不超过 30 天；同一用户对同一设备不能同时存在待审批或在借记录；设备维修中 / 已报废 / 库存不足时不可申请。
4. **并发控制**：审批、归还、催还与逾期扫描均使用数据库事务（`READ_COMMITTED`），并用 `SELECT ... FOR UPDATE` 锁定借用记录；审批扣库存采用条件更新（`WHERE available >= ?`），影响行数为 0 即回滚；归还使用 `LEAST(available + ?, stock)` 保证不超总库存。
5. **逾期扫描**：应用启动时立即全量扫描一次（逾期 + 即将到期），之后每 30 分钟扫描一次；到期的借用中记录自动置为已逾期并生成站内提醒；管理员进入逾期台账时也会触发一次逾期扫描。
6. **报修状态机与设备联动**：工单 `0 待处理 → 1 处理中 / 2 已完成 / 3 已报废`，`1 处理中 → 2 已完成 / 3 已报废`；`2、3` 为终态不可再流转，同状态重复提交会被拒绝。处理时以 `SELECT ... FOR UPDATE` 锁定工单行；联动规则：提交报修 / 处理中 → 设备维修中（`status=1`）；已完成 → 设备正常（`status=0`）；已报废 → 设备报废（`status=2`）且可用量清零（`available=0`，归还 SQL 不再回补）。存在未结束报修工单的设备禁止删除。写操作仅 POST。
7. **权限控制**：`LoginFilter` 做登录拦截、静态资源放行与**管理端 JSP 页面级拦截**（非管理员 403）；管理接口内部再做 `role == 1` 细粒度校验；学生归还校验记录归属；图片上传仅管理员；CSV 导出按角色裁剪类型，导出文件名统一为 `模块_范围_时间戳.csv`（管理员范围为 `admin`，学生为 `student_<用户名>`，时间戳 `yyyyMMddHHmmss`）。逐项检查见 [docs/权限控制检查表.md](docs/权限控制检查表.md)。
8. **上传安全**：登录 + 管理员双重校验，图片上传执行后缀白名单（`.jpg` / `.jpeg` / `.png` / `.gif`，统一转小写比对）、`ImageIO` 真实解码、2MB 大小与 4000 像素上限三重校验，文件名使用 UUID 重命名。

## 七、项目文档

| 文档 | 路径 | 说明 |
|---|---|---|
| 需求文档 | [docs/需求文档.md](docs/需求文档.md) | 项目背景、角色权限、功能需求、业务规则、非功能需求、验收标准 |
| 架构与数据库文档 | [docs/架构与数据库文档.md](docs/架构与数据库文档.md) | 分层架构、模块职责、功能模块设计（Mermaid 时序图/流程图/状态图）、数据字典、状态字典、索引设计 |
| 权限控制检查表 | [docs/权限控制检查表.md](docs/权限控制检查表.md) | 全部 JSP 与 Servlet 接口的权限控制逐项检查、加固项与回归验证 |
| 部署验证材料 | [docs/部署验证材料.md](docs/部署验证材料.md) | 实验七留档 + 中期演示素材：WAR 产物清单、Tomcat 访问日志与采集命令、Druid 连接池配置与验证、审批流程录屏分镜、逾期催还触发条件、报修状态测试用例、6.4 逾期扫描调用链演示、2026-12-30 运行期实测与第 3 版审查复核（第八节） |
| 运行期实测证据 | [docs/evidence/exp7/README.md](docs/evidence/exp7/README.md) · [docs/evidence/demo/](docs/evidence/demo/) | 2026-12-30 在 Tomcat 11 + MySQL 8 实测留档：构建校验、启动/访问日志、连接池查询、审批 SQL 核对、催还二次被拒截图、报修状态 13 条用例矩阵；`third_review_checks.txt` 为第 3 版复核（导出命名、上传白名单、催还限频、报废联动）实测输出 |
| AI 辅助开发日志 | [AI_LOG.md](AI_LOG.md) | 开发过程中 AI 辅助的关键节点、审查结论、代码引用与验证证据 |
| 配置说明 | [配置说明.md](配置说明.md) | 运行环境、依赖配置、部署步骤、数据字典、排错清单、安全说明 |
| 数据库初始化脚本 | [sql/lab_equipment.sql](sql/lab_equipment.sql) | 全量初始化脚本（5 张表 + 演示数据） |
| 增量升级脚本 | [sql/upgrade_v2.sql](sql/upgrade_v2.sql) | 幂等升级脚本 |
| CI 构建配置 | [.github/workflows/build.yml](.github/workflows/build.yml) | JDK 24 下打包并校验 `lab_equipment.war` |
| 答辩 PPT | [答辩材料/答辩PPT/实验室设备借用管理系统-答辩PPT.pptx](答辩材料/答辩PPT/实验室设备借用管理系统-答辩PPT.pptx) | 9 页答辩汇报：选题取舍、架构、关键决策、运行界面、AI 使用、验证与风险、答辩题目页 |
| 演示脚本 | [答辩材料/演示脚本.docx](答辩材料/演示脚本.docx) | 10 分钟答辩时间表、逐字稿、系统演示分步脚本与质询准备 |
| 答辩演讲稿 | [答辩材料/答辩演讲稿.docx](答辩材料/答辩演讲稿.docx) | 逐页照读稿、60 秒极简版、转场句与数字小抄 |
| AI 使用情况说明 | [答辩材料/AI使用情况说明.docx](答辩材料/AI使用情况说明.docx) | AI 工具与边界分级、12 条关键记录摘要、典型处置案例、验证证据与诚实声明 |

### 7.1 实验报告索引（实验一 ~ 实验八，全部已入库）

| 报告 | 原始日期 | 主题 | 状态 |
|---|---|---|---|
| `实验一 JavaEE8开发环境搭建与Servlet基础.docx` | 2026-09-15 | 环境搭建与 Servlet 生命周期 | 已入库 |
| `实验二 JSP-Servlet MVC与JDBC CRUD实践.docx` | 2026-09-22 | JSP/Servlet MVC 与 JDBC CRUD | 已入库 |
| `实验三 会话、过滤器、JSTL与分层重构.docx` | 2026-09-29 | Session、Filter、JSTL 与分层重构 | 已入库 |
| `实验四 AI辅助编程入门与个人项目正式选题.docx` | 2026-10-13 | AI 辅助编程入门与选题 | 已入库 |
| `实验五 核心业务闭环与首次外部部署.docx` | 2026-10-20 | 核心业务闭环与首次外部部署 | 已入库 |
| `实验六 配对编程与搭档项目首次部署.docx` | 2026-10-27 | 配对编程与搭档项目部署 | 已入库 |
| `实验七 双向部署确认与部署加固.docx` | 2026-11-03 | 双向部署确认与部署加固 | 已入库（附录见 `docs/部署验证材料.md`） |
| `实验八 GitHub最终提交与课程总结.docx` | 2026-11-10 | GitHub 最终提交与课程总结 | 已入库（2026-12-30 追加期末补充） |

> 说明：实验四、五、六报告均在仓库中（`git ls-files "*.docx"` 可核对 8 份）；报告保留各阶段提交时的原始记录与技术基线（JavaEE 8 / `javax.*` / Tomcat 9），当前代码已迁移到 Jakarta EE 10 / `jakarta.*` / Tomcat 11 / JDK 24，差异与原因见 `AI_LOG.md` 2026-11-03 记录与第九节说明。实验七、实验八以附录形式补充了期末整改与答辩材料说明。

## 八、提交规范

仓库采用约定式提交（Conventional Commits）格式：`类型(模块): 描述`，描述使用中文或英文均可，需说明「做了什么」而不是「update / fix bug」。

| 类型 | 含义 | 示例 |
|---|---|---|
| `feat` | 新功能 | `feat(borrow): 实现借用申请表单校验` |
| `fix` | 缺陷修复 | `fix(login): 修复会话超时跳转异常` |
| `docs` | 文档变更 | `docs(architecture): 补全逾期管理与报修工单模块设计` |
| `build` | 构建/依赖配置 | `build(pom): 统一 JDK 24 编译属性并引入 Druid 连接池依赖` |
| `ci` | 持续集成配置 | `ci(build): 新增 GitHub Actions 构建并校验 lab_equipment.war 产物` |
| `chore` | 杂项/清理 | `chore(repo): 移除测试产物备份与重复手工 jar，完善忽略规则` |
| `refactor` / `test` | 重构 / 测试 | `refactor(dao): 抽取 BaseDAO 统一占位符绑定` |

本仓库 2026-12-28 的提交记录均按该格式书写，例如：

- `fix(security): 拦截非管理员直接访问管理 JSP 并校验归还归属`
- `fix(repair): 报修处理改为 POST 并补充管理员校验与 flash 提示`
- `fix(upload): 图片上传接口限定管理员调用并规范异常日志`
- `fix(export): 限制非管理员导出逾期台账与统计类数据`
- `feat(db): 基于 Druid 实现数据库连接池并调整配置覆盖优先级`

## 九、已知事项与后续优化

- `src/main/resources/db.properties` 仍在版本库中并包含本机数据库口令，公开仓库场景下应改为模板 + 环境变量或不跟踪的本地配置（当前已支持 `-Dlab.db.password=...` 与 `-Dlab.db.url=...` 覆盖）。
- 密码使用 SHA-256 摘要存储，当前未加随机盐；后续可升级为加盐哈希或 BCrypt。
- 写操作仅接受 POST，但尚未引入 CSRF Token；后续可增加 Token 校验与 SameSite Cookie。
- 归还状况为「损坏 / 丢失」时当前仅记录并通知，库存统一恢复；后续可在损坏时自动将设备置为维修中并扣减库存。
- ~~报修处理未限制前置状态~~（已于 2026-12-30 修复：`RepairServiceImpl#canTransit` 状态机校验 + 工单行锁 + 报废联动设备 `available=0`，并补充 JSP 操作按钮与测试用例，见 `docs/部署验证材料.md` 第六节）。
- `/test/addEq` 为演示用测试数据接口（已限制仅管理员），正式交付前可移除。
- 课程实验报告（实验一 ~ 实验八）是各阶段提交时的真实记录，技术基线为当时的 JavaEE 8 / `javax.*` / Tomcat 9；当前仓库实现已迁移到 Jakarta EE 10 / `jakarta.*` / Tomcat 11 / JDK 24，以仓库实际代码与 `pom.xml` 为准。实验报告会随开发与整改持续补充留档材料（见 [docs/部署验证材料.md](docs/部署验证材料.md)）。
