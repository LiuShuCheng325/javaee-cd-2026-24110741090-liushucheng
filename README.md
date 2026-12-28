# 实验室设备借用管理系统（lab-equipment）

> Java EE 课程设计 · 2026 · 软件工程专业  
> 仓库规范名：`javaee-cd-2026-24110741090-liushucheng`

| 项目 | 内容 |
|---|---|
| 作者 | 刘书成 |
| 学号 | 24110741090 |
| 班级 | 2024 级软件工程 2 班 |
| 年份 | 2026 |
| 仓库地址 | https://github.com/LiuShuCheng325/javaee-cd-2026-24110741090-liushucheng |
| 版本 | v1.0-SNAPSHOT |
| 部署包 | `lab_equipment.war` |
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
| 归还验收 | 归还设备并登记归还状况（完好 / 损坏 / 丢失） | 代归还、查看逾期台账 |
| 逾期管理 | 查看本人逾期记录 | 逾期台账、一键催还（同一记录每日限催一次） |
| 报修工单 | 提交报修申请、查看本人报修进度 | 处理报修（处理中 / 已完成 / 已报废），联动设备状态 |
| 站内提醒 | 即将到期、逾期、审批结果、系统通知，未读计数 | 同左 |
| 数据看板 | 个人借用统计 | 设备总数、库存、借用趋势、设备类别分布等 |
| 数据导出 | — | 借用记录 CSV 导出（UTF-8 带 BOM，Excel 可直接打开） |
| 用户管理 | — | 用户分页查询、编辑、删除 |

## 三、技术栈

| 层次 | 技术选型 |
|---|---|
| 视图层 | JSP 3.1 + JSTL 3.0 + EL + 原生 CSS / JavaScript |
| 控制层 | Servlet 6.0（Jakarta EE 10，`jakarta.servlet.*`） |
| 业务层 | 普通 Java 类（Service 接口 + ServiceImpl 实现） |
| 持久层 | JDBC `PreparedStatement` + Apache Commons DbUtils 1.7 |
| 数据库 | MySQL 8.x，InnoDB，utf8mb4 |
| 构建工具 | Apache Maven 3.9.x，打包方式 `war` |
| 运行环境 | JDK 24 + Apache Tomcat 11.x |

> 说明：运行与编译版本必须对齐。`pom.xml` 启用了 `--enable-preview`，编译与运行需使用同一 JDK 主版本（24）；项目使用 `jakarta.servlet.*`，需部署在 Tomcat 10+（实测 11.0.20）。详细环境配置与排错见 [配置说明.md](配置说明.md)。

## 四、仓库结构

```
javaee-cd-2026-24110741090-liushucheng/
├── README.md                       # 项目总览与快速开始（本文件）
├── AI_LOG.md                       # AI 辅助开发日志（建议 → 审查 → 采纳/拒绝 → 验证）
├── 配置说明.md                      # 环境、依赖、部署、排错、安全配置详解
├── pom.xml                         # Maven 构建配置
├── docs/
│   ├── 需求文档.md                  # 角色、功能需求、业务规则、非功能需求、验收场景
│   └── 架构与数据库文档.md           # 分层架构、请求链路、ER 图、表结构、状态字典
├── sql/
│   ├── lab_equipment.sql           # 数据库全量初始化脚本（建库建表 + 演示数据）
│   └── upgrade_v2.sql              # 增量升级脚本（幂等，可重复执行）
├── src/main/java/com/lab/
│   ├── servlet/                    # 控制层：按业务域划分子包
│   ├── service/                    # 业务层：接口 + impl 实现
│   ├── dao/                        # 持久层：接口 + impl 实现
│   ├── entity/                     # 实体与统计模型
│   ├── filter/                     # 编码过滤器、登录拦截过滤器
│   ├── listener/                   # 逾期扫描监听器（启动全量扫描 + 定时扫描）
│   ├── exception/                  # 业务异常、数据访问异常
│   └── util/                       # DBUtil、SHA256Util、UploadUtil、Pagination 等
├── src/main/resources/
│   └── db.properties               # 数据库连接配置
├── src/main/webapp/
│   ├── admin/ borrow/ equipment/ notice/ repair/   # 各业务域 JSP 页面
│   ├── common/ css/ js/ error/ upload/              # 公共片段、静态资源、错误页、上传目录
│   └── WEB-INF/web.xml             # 编码过滤器、欢迎页、错误页、Session 配置
└── 实验一 ~ 实验八 *.docx           # 课程实验报告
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

### 5.3 修改数据库连接

编辑 `src/main/resources/db.properties`，将用户名、密码改为本机 MySQL 配置：

```properties
jdbc.driver=com.mysql.cj.jdbc.Driver
jdbc.url=jdbc:mysql://127.0.0.1:3306/lab_equipment?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
jdbc.username=root
jdbc.password=你的数据库密码
```

也支持通过 JVM 系统属性 `-Dlab.db.url=...`、`-Dlab.db.username=...`、`-Dlab.db.password=...` 临时覆盖。

### 5.4 构建与部署

```bash
# 1. 打包
mvn clean package -DskipTests

# 2. 拷贝 WAR 到 Tomcat（先清理旧的部署目录与 work 缓存）
cp target/lab_equipment.war "$TOMCAT_HOME/webapps/"

# 3. 启动 Tomcat 后访问
# http://localhost:8080/lab_equipment/login.jsp
```

Windows 下的完整命令（含清理、启停、日志查看）见 [配置说明.md](配置说明.md) 第十节与附录 B。

### 5.5 演示账号

演示账号密码均为 `123456`（数据库中存储其 SHA-256 摘要）。

| 角色 | 用户名 | 密码 | 姓名 |
|---|---|---|---|
| 管理员 | `admin` | `123456` | 系统管理员 |
| 学生 | `student` | `123456` | 张三 |
| 学生 | `2024001` | `123456` | 李四 |
| 学生 | `2024002` | `123456` | 王五 |
| 学生 | `LYW325` | `123456` | 李昱韦 |

## 六、核心业务规则摘要

1. **库存口径**：`available = stock − Σ(quantity WHERE status IN (1, 4))`。提交申请不扣库存，管理员审批通过时在事务中扣减，归还时恢复且不超过总库存。
2. **借用状态机**：`0 待审批 → 1 已通过(借用中) → 3 已归还`；`0 → 2 已驳回`；`1 → 4 已逾期`（由逾期扫描自动推进）。仅 `1 / 4` 状态可归还，仅 `1 / 4` 状态可催还。
3. **借用校验**：借用数量 > 0；预计归还时间晚于借用时间；单次借用时长不超过 30 天；同一用户对同一设备不能同时存在待审批或在借记录；设备维修中 / 已报废 / 库存不足时不可申请。
4. **并发控制**：审批与归还均使用数据库事务，并用 `SELECT ... FOR UPDATE` 锁定借用记录；审批扣库存采用条件更新（`WHERE available >= ?`），影响行数为 0 即回滚；归还使用 `LEAST(available + ?, stock)` 保证不超总库存。
5. **逾期扫描**：应用启动时立即全量扫描一次，之后每 30 分钟扫描一次；到期的借用中记录自动置为已逾期并生成站内提醒；管理员进入逾期台账时也会触发一次扫描。
6. **报修联动**：提交报修 / 处理中 → 设备置为维修中（`status=1`）；已完成 → 恢复正常（`status=0`）；已报废 → 置为报废（`status=2`）。
7. **权限控制**：`LoginFilter` 做登录拦截与静态资源放行，各管理员接口内部再做 `role == 1` 细粒度校验，防止纵向越权。
8. **上传安全**：图片上传执行后缀白名单、`ImageIO` 真实解码、大小与像素上限三重校验，文件名使用 UUID 重命名。

## 七、项目文档

| 文档 | 路径 | 说明 |
|---|---|---|
| 需求文档 | [docs/需求文档.md](docs/需求文档.md) | 项目背景、角色权限、功能需求、业务规则、非功能需求、验收标准 |
| 架构与数据库文档 | [docs/架构与数据库文档.md](docs/架构与数据库文档.md) | 分层架构、模块职责、请求链路、ER 图、表结构、状态字典、索引设计 |
| AI 辅助开发日志 | [AI_LOG.md](AI_LOG.md) | 开发过程中 AI 辅助的关键节点、审查结论与验证证据 |
| 配置说明 | [配置说明.md](配置说明.md) | 运行环境、依赖配置、部署步骤、排错清单、安全说明 |
| 数据库初始化脚本 | [sql/lab_equipment.sql](sql/lab_equipment.sql) | 全量初始化脚本（5 张表 + 演示数据） |
| 增量升级脚本 | [sql/upgrade_v2.sql](sql/upgrade_v2.sql) | 幂等升级脚本 |

## 八、已知事项与后续优化

- `pom.xml` 中 `<properties>` 的 `source/target=21` 已被 `maven-compiler-plugin` 的 24 覆盖，最终以插件配置为准，建议后续统一并删除冗余属性。
- 密码使用 SHA-256 摘要存储，当前未加随机盐；后续可升级为加盐哈希或 BCrypt。
- `src/main/resources/db.properties` 仍在版本库中并包含本机数据库口令，公开仓库场景下应改为模板 + 环境变量或迁移到未跟踪的本地配置。
- `src/main/webapp/WEB-INF/lib` 下存在历史手工 jar，与 Maven 依赖重复，建议清空并统一由 `pom.xml` 管理，避免 JSTL 版本冲突。
- `/test/addEq` 为演示用测试数据接口，正式交付前可移除。
- 课程实验报告中的技术基线（JavaEE 8 / `javax.*` / Tomcat 9）与当前仓库实际实现（Jakarta EE 10 / `jakarta.*` / Tomcat 11 / JDK 24）存在差异，以仓库实际代码与 `pom.xml` 为准。
