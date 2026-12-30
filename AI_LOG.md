# AI 辅助开发日志（AI_LOG）

| 项目 | 内容 |
|---|---|
| 项目名称 | 实验室设备借用管理系统（lab-equipment） |
| 开发者 | 刘书成（24110741090，2024 级软件工程 2 班） |
| 记录周期 | 2026-09-15 ~ 2026-12-28 |
| 记录目的 | 记录开发过程中使用 AI 编程助手的真实过程：在什么任务上用了 AI、AI 给出了什么建议、我如何审查与取舍、最终如何验证 |

> 说明：本日志按时间倒序/顺序混合不重要，按开发阶段顺序排列；每条记录包含「任务背景 → AI 建议 → 我的审查与处置 → 验证证据」四部分。AI 只作为辅助工具，所有入库代码均经过编译、部署与浏览器实测，关键业务规则与安全决策由本人确认。

---

## 一、使用概况

| 维度 | 说明 |
|---|---|
| 使用的 AI 工具 | IDE 内置 AI 编程助手（对话式代码生成、报错解释、SQL 片段生成、JSP 片段生成） |
| 主要用途 | ① 生成重复性骨架代码（实体 getter/setter、DAO 模板、JSP 表单）；② 解释异常栈与定位思路；③ 生成测试 SQL / 演示数据；④ 文档初稿整理 |
| 不交给 AI 的部分 | 技术选型与版本基线决策、数据库表结构与状态机设计、事务与并发方案、权限与上传安全策略、最终验收 |
| 采纳情况 | 直接采纳少量模板代码；多数为「修改后采纳」；对与技术基线冲突、存在安全风险或破坏分层的建议明确拒绝 |
| 教训总结 | AI 默认按互联网常见栈（Spring Boot 3 / JPA / jakarta 或 javax 混用）回答，必须先用项目约束校验；AI 生成的 SQL 与文件操作代码是注入与越权高发区，必须逐行审查 |

---

## 二、详细记录

### 2026-09-15｜实验一：环境搭建与版本基线

- **任务背景**：安装 JDK、Maven、Tomcat、MySQL，创建 Maven Web 工程并跑通第一个 Servlet。
- **AI 建议**：
  1. 推荐使用 Spring Boot 3 + 内嵌 Tomcat，称「无需安装外部容器」；
  2. 生成的 `pom.xml` 使用 `jakarta.servlet-api 6.0` 并建议 Tomcat 10+。
- **审查与处置**：
  - 拒绝 Spring Boot 3：课程要求手写 Servlet 理解请求生命周期，且当时课程基线为 JavaEE 8 / `javax.servlet.*` / Tomcat 9。
  - 记录下 `javax.*` 与 `jakarta.*`、Tomcat 9 与 Tomcat 10+ 的对应关系：Tomcat 9 只识别 `javax.servlet.*`，Tomcat 10+ 只识别 `jakarta.servlet.*`，两者混用会在部署时报 `ClassNotFoundException` 或 Servlet 无法映射。
  - 当时按课程基线落地；后期本机环境统一升级到 JDK 24 + Tomcat 11 时，才整体迁移为 `jakarta.servlet.* 6.0` + JSTL 3.0（见 2026-11-03 记录），并同步更新 `pom.xml`，没有出现两套命名空间共存。
  - **代码引用**：拒绝 Spring Boot 建议后的实际落点——`pom.xml` 第 28-84 行声明全部依赖（`jakarta.servlet-api 6.0.0` 第 29-33 行、JSP API 第 36-41 行、JSTL 3.0 第 47-56 行、MySQL 驱动、DbUtils、Druid 第 72-77 行、commons-codec），第 87-114 行配置构建：`<finalName>lab_equipment</finalName>` 在第 88 行，`maven-compiler-plugin` 第 101-112 行固定 `source/target=24` 与 `--enable-preview`；项目中没有任何 Spring Boot / JPA 依赖。
- **验证证据**：`mvn package` 编译通过；WAR 部署到 Tomcat 后首页可访问；实验一报告记录了版本清单与部署对比。

---

### 2026-09-22｜实验二：JSP / Servlet MVC 与 JDBC CRUD

- **任务背景**：实现设备台账的列表查询与新增，建立 Controller—Service—DAO 分层。
- **AI 建议**：
  1. JSP 列表使用 scriptlet（`<% for (...) { %>`）循环输出；
  2. DAO 中用字符串拼接 SQL，例如 `"select * from equipment where eq_name like '%" + name + "%'"`；
  3. 建议引入 JPA / Hibernate 简化持久层。
- **审查与处置**：
  - 拒绝 JPA：课程目标是掌握 JDBC 与 `PreparedStatement`，ORM 会掩盖底层细节。
  - 将 scriptlet 改为 JSTL `c:forEach` / `c:if` 输出；将拼接 SQL 改为 `?` 占位符绑定，分页 `LIMIT` 参数同样走占位符。
  - 统一改为 `try-with-resources` / `finally` 关闭 `Connection`、`PreparedStatement`、`ResultSet`，避免连接泄漏。
  - **代码引用**：`src/main/java/com/lab/dao/impl/BaseDAO.java` 第 49-75 行 `executeUpdate(Connection, String, Object...)` 使用 `conn.prepareStatement(sql)`（第 55 行）并循环 `setObject(i + 1, param)` 绑定占位符，NULL 统一 `setNull(i + 1, Types.VARCHAR)`（第 61 行）；关键字查询与分页 `LIMIT` 的占位符绑定见 `EquipmentDAOImpl.java` 的 `findPage` / `count` 方法（`LIKE CONCAT('%', ?, '%')`、`LIMIT ?, ?`）。
- **验证证据**：以 `' OR '1'='1` 作为设备名称关键字提交，查询结果为空且未报 SQL 语法错误，确认注入无效；浏览器新增设备后数据库客户端可查到对应记录。

---

### 2026-09-29｜实验三：会话、过滤器与 JSTL 改造

- **任务背景**：增加登录 / 注销、受保护页面拦截、编码过滤器，并把页面全部改造为 JSTL + EL。
- **AI 建议**：
  1. 登录成功后直接 `response.sendRedirect("index.jsp")`，不做 Session 校验；
  2. 在 `web.xml` 中配置 `LoginFilter`，同时类上保留 `@WebFilter("/*")`。
- **审查与处置**：
  - 改为登录成功写入 `HttpSession` 的 `user` 属性，注销时 `session.invalidate()`；受保护页面由 `LoginFilter` 统一校验。
  - 拒绝重复注册过滤器：`@WebFilter` 与 `web.xml` 同时声明会让同一请求执行两遍过滤器链，本项目曾因此出现 **302 重定向循环**。最终只保留 `@WebFilter("/*")`，并在 `web.xml` 中以注释标明不可重复配置。
  - 过滤器顺序：`EncodingFilter` 放在 `web.xml` 中并映射 `/*`，先于注解过滤器执行，保证参数解析前编码已生效。
  - 过滤器只做「拦截与放行」，管理员鉴权下沉到各 Servlet 的 `requireAdmin()`，避免把页面级判断当作安全边界。
- **验证证据**：未登录访问 `/equipment?action=list` 被重定向至登录页；登录后可正常访问；注销后回退按钮访问受保护页面再次被拦截；Tomcat 日志无循环重定向记录。

---

### 2026-10-13｜实验四：AI 辅助编程与设备台账 MVP

- **任务背景**：正式引入 AI 辅助编程，完成设备台账「列表 + 新增」初始 MVP。
- **AI 建议**：
  1. Servlet 中直接 `new EquipmentDAOImpl()` 调用 DAO；
  2. 分页参数用字符串拼接 `"limit " + page + ",10"`；
  3. 搜索关键字使用 `" OR 1=1 -- "` 之类的方式「简化」校验（严重错误）；
  4. 提交按钮不做任何服务端校验，仅靠前端 `required`。
- **审查与处置**：
  - 改为构造注入 Service 接口，Servlet 不感知 DAO 实现，保持分层依赖方向。
  - 分页与关键字全部改为占位符参数绑定，页码做正整数解析、非法值回落为 1。
  - 彻底拒绝 `OR 1=1` 类建议，所有约束在 Service 层做服务端校验（名称必填、库存为非负整数、可用数量不超过总库存）。
  - 采纳 AI 生成的实体类、表单片段与部分页面样式，但逐个补齐了 `c:out` 转义与字段校验。
- **验证证据**：编译打包通过；新增设备后列表可见；非法页码（`page=abc`、负数）回落第一页且无异常栈。

---

### 2026-10-20｜实验五：借用业务闭环与 AI 代码三层审查

- **任务背景**：实现「学生提交申请 → 管理员审批 → 学生归还」的核心闭环，并对 AI 生成代码做正确性、安全性、可维护性审查。
- **AI 建议**：
  1. `apply()` 中先 `borrowDAO.insert()` 再 `equipmentDAO.updateStatus()`，两步各自获取连接、未包在同一事务；
  2. 重复申请校验用 `"select count(*) from borrow_record where user_id=" + userId + " and equipment_id=" + eqId`；
  3. 归还时直接 `available = available + quantity`，不设上限；
  4. 审批通过时先查库存再更新，但更新语句不带库存条件。
- **审查与处置**：
  - 采纳「事务」思路并改为 `DBUtil.beginTransaction()` 手动事务：同一连接传入 DAO 重载方法，任何异常统一回滚。
  - 重复申请校验改为占位符参数绑定，并追加「仅统计待审批 / 借用中 / 已逾期」的状态条件，避免把已归还记录当占用。
  - 归还改为 `available = LEAST(available + ?, stock)`，防止并发或脏数据导致可用数量超过总库存。
  - 审批扣减改为 `UPDATE equipment SET available = available - ? WHERE id = ? AND available >= ?`，影响行数为 0 即抛业务异常并回滚；同时用 `SELECT ... FOR UPDATE` 锁定借用记录，防止同一申请被重复审批。
  - AI 曾建议把数据库密码、上传目录写成 `static final` 常量放在 Servlet 中，已拒绝：口令硬编码在源码中会随仓库公开，改为读取 `db.properties` 并支持 JVM 系统属性覆盖。
  - **代码引用**：`BorrowServiceImpl.java` 第 59-119 行 `apply`（事务重读设备第 84-96 行、同一用户重复申请校验第 94 行）、第 127-172 行 `approve`（`findByIdForUpdate` 第 138 行、条件扣减库存第 147-151 行）、第 180-224 行 `returnEquipment`（`LEAST` 库存恢复第 202-203 行）、第 227-268 行 `remind`（每日去重与计数更新）；`DBUtil.java` 第 212-229 行 `beginTransaction`、第 229-260 行 `commit/rollback`、第 262-278 行 `closeQuietly`；`BorrowRecordDAOImpl.java` 第 277 行 `findByIdForUpdate`、第 327 行 `existsActive`；`EquipmentDAOImpl.java` 第 177 行 `deductAvailable`、第 196 行 `restoreAvailable`。
- **验证证据**：审批通过后设备可用数量减少对应数量；库存不足时审批失败并提示「库存不足，无法通过审批」，数据库无半成品记录；同一申请重复点击审批提示「该申请已被审批」；归还后库存恢复且不超过总库存。

---

### 2026-10-27｜实验六：配对部署与文档可复现性

- **任务背景**：交换仓库，从 `git clone` 开始独立部署搭档项目，并审查自己项目的部署说明。
- **AI 建议**：
  1. 部署失败时「把 Tomcat 升到最新版就好」；
  2. 写一份通用部署脚本，自动修改系统环境变量与 MySQL 配置。
- **审查与处置**：
  - 拒绝直接升级 Tomcat：搭档项目与课程基线使用 `javax.*`，升级到 Tomcat 10+ 反而会让 Servlet 全部失效；应先看报错栈与版本匹配关系再决策。
  - 拒绝自动改系统环境变量的脚本：副作用大且不可控，改为在文档中写清单式命令，由使用者逐条确认执行。
  - 根据搭档反馈补充部署文档：明确先清 `webapps` 解压目录与 `work` 缓存、WAR 文件名与访问路径、数据库脚本执行顺序。
- **验证证据**：搭档按更新后的步骤从零部署成功；实验六报告记录了预判的 3 个卡点与实际是否发生。

---

### 2026-11-03｜实验七：部署加固与 JSTL 版本冲突排查

- **任务背景**：项目部署加固；页面出现 `c:if` 标签 EL 表达式被判定为无效表达式的启动异常。
- **AI 建议**：
  1. 报错「The function or attribute 'test' is not valid」时，建议把 `pom.xml` 中 JSTL 2.0 与 3.0 的依赖都保留，或直接改用 scriptlet；
  2. 建议把 `pom.xml` 编译级别从 24 降到 21「兼容性更好」。
- **审查与处置**：
  - 定位到根因：`WEB-INF/lib` 中同时存在 JSTL 2.0 与 3.0 的 jar，容器加载到 2.0 的 `TagValidator`，把 `c:if` 的 EL 判为非法。处置：`pom.xml` 只保留 `jakarta.servlet.jsp.jstl-api 3.0.0` + `org.glassfish.web:jakarta.servlet.jsp.jstl 3.0.1`，清理 `WEB-INF/lib` 中手工复制的旧 jar，并在 `pom.xml` 写注释说明原因。
  - 拒绝改用 scriptlet，坚持 JSTL + EL。
  - 拒绝降级到 JDK 21：`maven-compiler-plugin` 启用了 `--enable-preview`，预览特性编译出的 class 带次版本标记，只能在完全相同的主版本上运行，降级编译再升回运行会报 `UnsupportedClassVersionError`；改为把编译与运行统一到 JDK 24，并记录到配置文档。
  - 采纳的加固项：禁止 IDEA 将编译产物写入 `src/main/webapp/WEB-INF/classes`（`.gitignore` 忽略）、`web.xml` 统一错误页与会话超时、上传目录三重校验（见下一条）。
  - **代码引用**：`pom.xml` 第 43-56 行为 JSTL 3.0 唯一依赖组（第 43-46 行注释写明「不能再同时引入 JSTL 2.0.x」的原因），第 101-112 行编译插件 `source/target=24` + `--enable-preview`；`src/main/webapp/WEB-INF/web.xml` 第 30-47 行错误页与 `session-timeout=30`；`src/main/webapp/WEB-INF/lib` 下重复手工 jar 已在 2026-12-28 清空，依赖统一由 `pom.xml` 管理。
- **验证证据**：清理后 `c:if` 页面正常渲染，Tomcat 启动无 JSTL 异常；`mvn clean package` 产物在 JDK 24 + Tomcat 11 下部署成功；配置说明「已知事项」记录了编译版本属性不一致问题。

---

### 2026-11-10｜实验八：上传安全与仓库提交

- **任务背景**：设备图片上传功能上线前做安全自查；整理 GitHub 仓库。
- **AI 建议**：
  1. 上传仅校验文件后缀是否为 `.png` / `.jpg`；
  2. 使用原始文件名保存到 `/upload`，方便调试；
  3. 仓库提交前把数据库连接信息一起上传，「方便老师直接运行」。
- **审查与处置**：
  - 在 AI 思路上补全为三层校验：后缀白名单（转小写比对）→ `ImageIO.read()` 真实解码（拦截改后缀的伪装文件）→ 文件大小 ≤ 2MB 且像素 ≤ 4000；文件名统一改为 UUID，杜绝路径穿越与同名覆盖。
  - 采纳「方便运行」的初衷但不提交真实口令：代码改为读取 `db.properties` 并给出兜底逻辑，文档中说明需要修改为本机配置。当前 `db.properties` 仍被版本库跟踪且含本机口令，已列为已知待整改项（应改为模板文件 + 未跟踪本地配置）。
  - 仓库补齐 `README.md`、`sql/` 脚本与 `配置说明.md`，并按课程要求整理实验报告。
- **验证证据**：伪装成 `.png` 的 JSP 木马与纯文本假图均被拦截，`/upload` 目录无残留文件；正常 JPG/PNG 上传后详情页可显示。

---

### 2026-11-17｜用户管理模块：编辑页面转发异常修复

- **任务背景**：管理员用户管理模块点击「编辑」时报 404。
- **AI 建议**：在 `UserManageServlet` 的 `edit` 分支里直接把用户对象写回响应，或跳回列表页让管理员重新输入。
- **审查与处置**：
  - 根据报错栈定位到 `edit` 分支转发到了不存在的 JSP 路径，且缺少独立的编辑页面。
  - 采纳 AI 提示的「先确认 `getRequestDispatcher` 路径是否真实存在」，但不采纳跳过编辑页的方案；新建 `src/main/webapp/admin/edit.jsp`，`edit` 分支先按 ID 查询用户写入 request 再 forward 到该页面，表单提交回 `UserManageServlet` 更新。
  - 同时检查了删除用户分支与角色字段回填，保证编辑时不会把角色误改。
  - **代码引用**：`src/main/java/com/lab/servlet/admin/UserManageServlet.java` 第 58-63 行 `case "edit"` 分支先查用户写入 request 再 `forward` 到 `/admin/edit.jsp`（第 62 行）；`src/main/webapp/admin/edit.jsp` 第 110-113 行角色下拉回填、第 160 行附近按角色展示提示；该页面在 2026-12-28 已由 `LoginFilter` 增加管理员直访拦截。
- **验证证据**：管理员列表点击编辑正常打开回填页面；修改姓名/电话/角色后列表即时更新；数据库查询字段一致。

---

### 2026-11-24｜逾期自动扫描与定时任务选型

- **任务背景**：需要把超过预计归还时间的借用记录自动标记为逾期并生成站内提醒。
- **AI 建议**：
  1. 引入 Spring `@Scheduled` 或 Quartz 实现定时任务；
  2. 在每次页面请求的 Filter 中顺便执行全量 UPDATE。
- **审查与处置**：
  - 拒绝引入 Spring / Quartz：为一个定时扫描引入完整框架或额外依赖，与项目「轻量无框架」的定位不符。
  - 采纳「容器生命周期驱动」的思路，使用 `@WebListener` 的 `ServletContextListener`：启动时先执行一次全量扫描，再用 `ScheduledExecutorService` 单线程每 30 分钟扫描一次；线程设为守护线程并在 `contextDestroyed` 中 `shutdownNow()`，避免容器重部署时线程泄漏。
  - 启动扫描失败只记录警告、不阻断应用启动（数据库可能尚未就绪）；定时任务内部捕获异常，防止一次失败导致后续调度被取消。
  - 拒绝在 Filter 中做全量更新：每个请求都写库会拖慢响应且难以控制并发。
  - 补充：管理员访问逾期台账时再触发一次扫描，保证页面展示的是最新逾期状态。
- **验证证据**：启动日志出现「启动扫描完成，本次新标记逾期 N 条」与「定时任务已启动」；把一条借用记录预计归还时间改到过去后重启，记录状态自动变为 4（已逾期）且产生 `type=2` 站内提醒。

---

### 2026-12-01｜催还提醒与重复催还限制

- **任务背景**：管理员在逾期台账对记录发起催还，需要防止重复打扰。
- **AI 建议**：每次点击都插入一条新通知，不做限制。
- **审查与处置**：
  - 业务上确定规则：同一记录每天最多催还一次；催还仅对「借用中」或「已逾期」记录开放。
  - 催还前校验最近一次催还时间是否为当天，并累加 `remind_count`、更新 `last_remind_time`，通知与计数更新放在同一事务中。
  - 写操作改为仅 POST 提交，GET 请求只提示并重定向，避免被链接预取或脚本误触发。
- **验证证据**：首次催还后学生通知中心出现逾期提醒；当日再次点击提示「今日已对该记录发送过催还提醒，请于明日再试」；数据库 `remind_count` 与 `last_remind_time` 正确更新。

---

### 2026-12-28｜仓库规范化与项目文档整理（第一轮）

- **任务背景**：按课程要求把仓库名改为 `javaee-cd-2026-24110741090-liushucheng`，并确保仓库包含 README、数据库脚本、AI_LOG、需求文档、架构与数据库文档。
- **AI 建议**：根据现有代码、SQL 脚本、`配置说明.md` 与实验报告生成文档初稿，并自动核对文档中的字段名、状态码与接口路径。
- **审查与处置**：
  - 仓库重命名通过 GitHub API 完成，本地 remote 同步更新，凭据沿用系统凭据管理器中保存的 GitHub 令牌。
  - 保留已有 `sql/lab_equipment.sql` 与 `sql/upgrade_v2.sql`，新增 `docs/需求文档.md`、`docs/架构与数据库文档.md`、`AI_LOG.md`，重写 `README.md`，形成「总览 → 需求 → 架构与数据库 → AI 过程记录 → 配置说明」的文档体系。
  - 对 AI 生成的文档逐项对照源码核验：表字段与 SQL DDL 一致、状态码与实体常量一致、Servlet 映射与 `@WebServlet` 一致、演示密码与 SQL 中的 SHA-256 摘要对应（`123456`）。
  - 在文档中如实记录已知不足：密码无盐、`db.properties` 含本机口令、管理端手工 jar、`/test/addEq` 测试接口、课程报告基线（`javax.*` / Tomcat 9）与仓库实际实现（`jakarta.*` / Tomcat 11）的差异。
- **代码引用**：字段与 DDL 核对来源 `sql/lab_equipment.sql` 第 16-115 行（5 张表）与 `sql/upgrade_v2.sql` 第 42-49、85-97 行（新增列与 `notice` 表）；Servlet 映射来源各 `@WebServlet` 注解（如 `BorrowServlet.java` 第 42 行、`RepairServlet.java` 第 27 行、`Admin` 包 `UserManageServlet.java` 第 17 行）；状态码来源 `BorrowRecord.java` 第 6-27 行、`Notice.java` 第 12-25 行、`Equipment.java` 第 27-33 行。
- **验证证据**：GitHub 仓库名与远程地址核对无误；文档按代码与 DDL 逐条核对完成；推送后远程仓库根目录可见 README.md、AI_LOG.md、docs/、sql/。

---

### 2026-12-28｜数据库事务设计复核与连接池接入

- **任务背景**：按课程审查反馈「在 AI_LOG 中新增 1 条关于数据库事务设计的记录」，对借用、归还、催还、报修、逾期扫描的数据库事务边界与并发控制做一次集中复核，并为部署验证补充数据库连接池配置。
- **AI 建议**：
  1. 建议在 Service 每个写方法里各自获取连接并直接 `conn.commit()`，`catch (Exception e)` 时统一打印堆栈；
  2. 建议把连接池配置写成 `DruidDataSource` 静态字段并在类加载时直接 `init()`；
  3. 建议用 `synchronized` 方法代替数据库行锁解决审批并发。
- **审查与处置**：
  - 采纳「全部写操作走显式事务」的方向，但拒绝把事务控制散落在方法体内：统一由 `DBUtil.beginTransaction()` 获取 `autoCommit=false`、隔离级别 `READ_COMMITTED` 的连接（`DBUtil.java` 第 212-229 行），`commit` / `rollback` 分别在 `try` 末尾与三个 `catch` 分支调用，`finally` 中 `DBUtil.closeQuietly(conn)` 归还连接（第 262-278 行，归还前把 `autoCommit` 恢复为 `true`）。
  - 拒绝仅用 `synchronized`：JVM 锁在多实例部署下失效，且会串行化所有请求；最终采用「行锁 + 条件更新」组合：审批/归还/催还/逾期扫描先 `SELECT ... FOR UPDATE` 锁定借用记录（`BorrowRecordDAOImpl.java` 第 277 行），审批扣库存用 `UPDATE equipment SET available = available - ? WHERE id = ? AND available >= ?`（`EquipmentDAOImpl.java` 第 177 行），影响行数为 0 即抛 `BusinessException` 回滚；归还用 `LEAST(available + ?, stock)`（第 196 行）防止超过总库存。
  - 拒绝在类加载阶段 `init()` 连接池：数据库未就绪时会导致类初始化失败（`ExceptionInInitializerError`），改为首次获取连接时延迟创建 `DruidDataSource` 单例（`DBUtil.java` 第 159-193 行），连接池参数由 `db.properties` 的 `druid.initialSize/minIdle/maxActive/maxWait` 配置并允许 `-Dlab.db.pool.*` 覆盖；同时把配置优先级调整为「系统属性 > db.properties > 兜底常量」，与文档描述一致（第 102-111 行）。
  - 复核发现两处事务/连接细节并一并处理：① 原 `closeQuietly` 直接 `conn.close()`，连接池复用时会带回未重置的事务状态 —— 已改为先恢复 `autoCommit=true` 再关闭；② `DBUtil` 原先先读 `db.properties` 再读系统属性，与「`-D` 覆盖」文档矛盾 —— 已调整顺序并同步更新 `docs/架构与数据库文档.md` 4.7 节与 `配置说明.md` 5.2 节。
- **事务边界清单（复核结果）**：

| 业务方法 | 事务内写操作 | 并发保护 | 代码位置 |
|---|---|---|---|
| `BorrowServiceImpl#apply` | 插入借用记录 + 写入申请通知 | 事务内重读设备与重复申请校验，提交不扣库存 | 第 59-119 行 |
| `BorrowServiceImpl#approve` | 条件扣库存 + 更新审批状态 + 审批通知 | `findByIdForUpdate` + `WHERE available >= ?` | 第 127-172 行 |
| `BorrowServiceImpl#returnEquipment` | `LEAST` 恢复库存 + 更新归还状态 + 归还通知 | `findByIdForUpdate` + 状态 1/4 校验 | 第 180-224 行 |
| `BorrowServiceImpl#remind` | 写催还通知 + 累加 `remind_count` + 更新 `last_remind_time` | `findByIdForUpdate` + 当日去重 | 第 227-268 行 |
| `RepairServiceImpl#add` | 设备置维修中 + 插入报修记录 | 同一事务、同一连接 | 第 41-69 行 |
| `RepairServiceImpl#updateStatus` | 更新工单状态/处理人/完成时间 + 联动设备状态 | 同一事务，异常整体回滚 | 第 72-124 行 |
| `OverdueServiceImpl#scanOverdue` | 置逾期(4) + 写逾期通知 + 累加提醒次数 | 事务内逐条 `findByIdForUpdate` 复核状态 + 当日去重 | 第 39-79 行 |
| `OverdueServiceImpl#scanDueSoon` | 写即将到期通知 + 累加提醒次数 | 当日去重；异常回滚 | 第 82-113 行 |

- **验证证据**：`mvn -o -q -DskipTests compile` 编译通过，`mvn -o -DskipTests clean package` 产出 `target/lab_equipment.war` 且包含 `WEB-INF/lib/druid-1.2.16.jar`；`DBUtil` 接入后连接获取路径为 `DruidDataSource#getConnection`（已核对 class 反编译签名与编译告警为零）。本轮本机 MySQL 服务未启动，未重新执行运行期压测；启动 MySQL 8 后按 `docs/部署验证材料.md` 第 3.2 节（`SHOW PROCESSLIST` / `Threads_connected`、`-Dlab.db.pool.maxActive=3` 覆盖）与 `docs/权限控制检查表.md` 第四节回归即可复验，结果应补记入部署验证留档。

---

### 2026-12-28｜按课程审查反馈整改仓库（第二轮）

- **任务背景**：根据课程 AI 审查意见（文档一致性 3 条、提交规范 2 条、AI 使用建议 2 条、后续动作 4 条）优化仓库代码、文档与提交记录。
- **AI 建议**：补全架构文档模块设计与数据字典；README 与 `pom.xml` 打包名称同步；补充构建说明与 GitHub Actions；AI_LOG 增加代码文件引用与 SQL 审查重点；检查 JSP 权限控制；准备实验七 Tomcat 访问日志与连接池材料。
- **审查与处置**：
  - **文档一致性**：`docs/架构与数据库文档.md` 第三章重写为「功能模块设计」，新增逾期管理（扫描流程图 + 催还时序图）、报修工单（时序图 + 状态联动图）、借用审批时序图、归还流程图；第四章改为「数据字典」，逐表列出 5 张表全部字段与 6 组枚举取值，并注明审查反馈中的 `notification` 实际表名为 `notice`；`docs/需求文档.md` 同步修正编号（FR-22 缺号）、导出权限、报修 POST 与验收场景 AC-16~AC-18；`配置说明.md` 清理演示账号、口令明文、过时属性说明。
  - **构建同步**：`pom.xml` 第 88 行 `finalName=lab_equipment` 与 README 部署包名一致；新增 `.github/workflows/build.yml`，在 JDK 24 下构建并断言 `target/lab_equipment.war` 存在且包含 `web.xml`、`LoginServlet.class`、`druid-*.jar`、`mysql-connector-j-*.jar` 后上传 artifact。
  - **权限加固（代码）**：`LoginFilter.java` 第 43-55 行将 `/upload` 移出白名单并新增管理端 JSP 清单，第 107-110 行非管理员直访返回 403；`BorrowServlet.java` 第 381-391 行归还前校验记录归属；`BorrowServlet.java` 第 411-416 行催还前置管理员校验；`RepairServlet.java` 第 138-141、187-208 行把报修处理改为 POST + 管理员校验；`UploadServlet.java` 第 35-39 行只允许管理员上传；`ExportServlet.java` 第 69-76 行限制非管理员导出逾期/趋势/类别数据；`allRepairs.jsp` 的「标记已处理」改为 POST 表单。逐页结果见 `docs/权限控制检查表.md`。
  - **AI 使用建议**：在上文各阶段记录中补入「代码引用」小节（文件 + 行号），并新增第三节「AI 生成 SQL / JSP / 事务代码审查清单」。
  - **仓库卫生**：移除根目录测试产物 `.test-artifacts-backup.sql` 与 `WEB-INF/lib` 下与 Maven 重复的 8 个手工 jar，`.gitignore` 增加 `.test-artifacts*` 与 `src/main/webapp/WEB-INF/lib/` 并去掉 BOM。
  - **构建配置修正**：打包后发现 `src/main/webapp/WEB-INF/lib` 被重新生成，定位到 `pom.xml` 的 `maven-war-plugin` 误用 `<webappDirectory>src/main/webapp</webappDirectory>`——该参数是「组装输出目录」，会把依赖与编译产物写回源码目录（历史上手工 jar 的来源）；已改为 `<warSourceDirectory>src/main/webapp</warSourceDirectory>`，重新 `mvn clean package` 后 `src/main/webapp/WEB-INF/` 仅剩 `web.xml`，构建产物只出现在 `target/`。
- **验证证据**：`mvn -o -q -DskipTests compile` 通过；`mvn -o -DskipTests clean package` 生成的 `target/lab_equipment.war` 名称、大小与内容校验通过（`unzip -l` 可见 `druid-1.2.16.jar`、`mysql-connector-j-8.0.33.jar`、`jakarta.servlet.jsp.jstl-3.0.1.jar` 等）；Git 历史新增提交均按 `类型(模块): 描述` 书写并在推送前用 `git log --oneline` 复核。

- **第三轮补充（2026-12-30，依据第 2 版审查意见）**：
  - **审查路径核对**：第 2 版意见引用的 `src/main/java/com/lab/equipment/controller/OverdueController.java`、`src/main/java/com/lab/equipment/service/RepairService.java`、`WebContent/WEB-INF/views/...` 在本仓库并不存在（本项目实际包名为 `com.lab.servlet` / `com.lab.service` / `com.lab.dao`，视图在 `src/main/webapp`）。逐条按真实代码路径复核如下：

    | 审查意见 | 实际位置 | 复核结论 | 处置 |
    |---|---|---|---|
    | 逾期管理仅基础查询、催还未实现、缺少每日限催一次 | `BorrowServiceImpl#remind`（第 227-268 行）、`OverdueServiceImpl#scanOverdue/scanDueSoon`（第 39-114 行）、`BorrowServlet#handleRemind`、`borrow/overdue.jsp` | 已完整实现：POST 催还、仅状态 1/4 可催、`isSameDay(lastRemind, now)` 拒绝同日重复催还、事务内 `findByIdForUpdate` + 写 `notice(type=2)` + `remind_count+1`；自动扫描启动即扫 + 每 30 分钟 + 进入逾期页再扫 | 逻辑无需改动；在 `docs/部署验证材料.md` 6.2 节补充触发条件、演示 SQL 与验证点 |
    | 报修工单缺少状态流转控制，已报废未联动设备可用状态 | `RepairServiceImpl#updateStatus`（原第 72-124 行）、`allRepairs.jsp` | **属实**：原实现只校验目标值 1/2/3，可将已完成/已报废工单改回处理中或重复处理；已报废只改 `equipment.status` 未清零 `available`；页面仅有「标记已处理」一个按钮 | 已修复：`RepairRecord.STATUS_*` 常量（第 8-18 行）；`RepairRecordDAO#findByIdForUpdate`（接口第 84 行，实现第 127 行）行锁；`updateStatus`（第 74-142 行）+ `canTransit`（第 164-174 行）状态机：0→1/2/3、1→2/3、2/3 终态；报废置 `available=0`；`EquipmentServiceImpl#validate` 第 146 行强制报废可用量为 0、`delete` 第 77 行拒绝删除有未结束工单的设备；`EquipmentDAOImpl#restoreAvailable` 第 198-200 行 SQL 加 `status <> 2`；`allRepairs.jsp` 补状态标签与「开始处理/完成/报废」POST 按钮 |
    | Service 层方法直接抛 `SQLException` | `src/main/java/com/lab/service` 全部接口与实现 | 不属实：Service 接口无 `throws`，`ServiceImpl` 8 处 `catch (SQLException)` 均回滚并包装为 `BusinessException`；DAO 统一包装 `DataAccessException`。但复核发现 `UserDAOImpl` 5 处 `catch (SQLException)` 仅记日志后返回 null/空集合，属于吞异常 | 已修复：`UserDAOImpl` 5 处 `catch` 块（第 38、64、90、120、146 行）改为 `throw new DataAccessException(..., e)`，与其他 DAO 一致 |
    | 多个 JSP 重复头部与权限校验逻辑，建议 `<jsp:include>` 复用 | `src/main/webapp/common/` 与 16 个带侧栏页面 | 部分属实：此前已用静态包含复用 `css/sidebar/navbar/footer/pager`，但每页仍重复 page 指令、taglib、未登录重定向、doctype/head/body 骨架 | 已重构：新增 `common/layout-top.jsp`（38 行）与 `common/layout-bottom.jsp`（9 行），16 个页面统一 `<%@ include %>`；**不使用 `<jsp:include>`**：`ctx`/`user`/`activeNav`/`qs` 是 page 作用域变量，动态包含无法共享且每请求有运行期开销，静态包含在翻译期展开；模板内集中一次未登录重定向 |
    | 补充管理员审批流程录屏、催还触发条件、报修状态测试用例 | `docs/部署验证材料.md` | 原文档只有部署留档，无演示素材 | 已新增第六节：6.1 审批流程录屏分镜 + 核对 SQL + 采集命令（录屏文件需本机运行后录制，不预置伪造素材）；6.2 催还触发条件与演示 SQL；6.3 报修状态 13 条测试用例（TC-RP-01~13） |
    | README 补充连接池示例、定时任务启动方式、常见错误排查 | `README.md` | 连接池示例已在 5.3 节；缺定时任务说明与系统化排错表 | 已新增 5.6 节（`OverdueScanListener` 生命周期、日志、手动触发、限制）与 5.7 节（12 类常见故障与处理）；仓库结构增加 `答辩材料/`、`common/layout-*` 与实验报告索引 |
    | 实验四/五/六报告缺失、提交信息不规范 | `git ls-files "*.docx"`、`git log` | 报告不属实：8 份实验报告全部在库（含实验四/五/六）；提交信息在 2026-12-28 已全部改为「类型(模块): 描述」 | README 7.1 增加实验报告索引与 `git ls-files` 核对说明；实验七、实验八追加 2026-12-30 期末补充说明；答辩 PPT、演示脚本、演讲稿、AI 使用情况说明入库 `答辩材料/` |
  - **答辩材料入库与一致性修正**：`答辩材料/答辩PPT/实验室设备借用管理系统-答辩PPT.pptx`、`演示脚本.docx`、`答辩演讲稿.docx`、`AI使用情况说明.docx`；演示脚本中已过期的「README 演示密码与登录页不一致、需修正 README」提示已删除（仓库 README 5.5、`sql/lab_equipment.sql`、`login.jsp` 三处演示账号与口令一致）。
  - **验证证据**：`mvn -o -q -DskipTests compile` 通过；`mvn -o -DskipTests clean package` 产出 `target/lab_equipment.war`；使用 Tomcat 11 Jasper `org.apache.jasper.JspC` 对 `src/main/webapp` 全部 29 个 JSP（27 页面 + 2 模板）执行 `-compile` 校验，输出「出现[0]个错误」，生成 29 个 `.class`；本机 MySQL 未启动（3306 未监听），报修状态机与催还的运行期验证需按 `docs/部署验证材料.md` 6.2/6.3 采集后补记。

### 2026-12-30｜运行期部署验证与证据入库（MySQL 8 启动后）

- **任务背景**：本机 MySQL 8（3306）启动后，按 `docs/部署验证材料.md` 第 5 节与第六节在真实 Tomcat 11 + MySQL 8 环境补做运行期验证，并将日志/截图/测试结果作为实验七与中期演示证据入库。
- **AI 建议**：由 AI 直接执行构建、部署、造数、发请求并采集真实输出；不预置或伪造日志与截图。
- **审查与处置**（AI 生成/执行的命令与结论逐项复核）：
  - **部署方式核对**：本机 8080 已被 IntelliJ IDEA 启动的另一课程项目（`D:\shiyan\lab-equipment`，根上下文）占用；未停该进程，另建隔离 `CATALINA_BASE`（仅改 `server.xml` 端口 8081/8006/8444）部署同一份 `target/lab_equipment.war`，数据库与 WAR 均来自本仓库。
  - **日志文案修正**：实测发现 `OverdueScanListener` 第 42、72 行把 `scanAll()` 返回的「本次新标记数」写成「当前逾期 N 条」，演示库已有 3 条逾期时启动日志却显示 0 条，易误读；已改为「本次新标记逾期 N 条」，同步更新 `README.md` 5.6 节日志示例与本日志 2026-11-24 条目。`scanOverdue()` 返回 `changed` 的语义未变，不影响业务。
  - **文档 SQL 修正**：`docs/部署验证材料.md` 6.1 节核对 SQL 原写 `SELECT ..., approve_time FROM borrow_record`，但 `borrow_record` 表（`sql/lab_equipment.sql`）并无 `approve_time` 列，实测报 `Unknown column 'approve_time'`；已从该 SQL 中删除该列（审批人、审批备注、状态仍在同一查询核对）。
  - **测试数据前置**：TC-RP-01 需「工单 0 + 设备维修中」，演示库中 `repair_record#3` 为 0 但 `equipment#11.status=0`，执行 `UPDATE equipment SET status=1 WHERE id=11` 造前置；TC-RP-11 直接插入 `borrow_record#13`（报废设备 5 上的借用中记录）；库存不足回滚用例直接插入 `quantity=999` 的待审批记录。所有造数均记录在 `docs/evidence/demo/repair_state_matrix.md`，用例结束后用 `sql/lab_equipment.sql` 整体重置演示库。
  - **页面提示提取**：以 `curl -L` 跟随 302 后抓取最终页面文本中的 flash 原文，而非仅凭 HTTP 状态码判断；学生越权 `POST /repair action=handle` 由 `RepairServlet#handleRepair` 重定向到 `/error/403.jsp`（数据库未变更），学生直访管理员 JSP 由 `LoginFilter` 返回真实 403（访问日志可查）。
- **实测结果**：
  - 构建：`mvn -o -DskipTests clean package` → `BUILD SUCCESS`，WAR 19,416,682 字节，含 `web.xml`、`LoginServlet.class`、`druid-1.2.16.jar`、`mysql-connector-j-8.0.33.jar`、`OverdueScanListener.class`、`borrow/overdue.jsp`。
  - 启动：`Druid 连接池已创建…maxActive=10`、`{dataSource-1} inited`、`[逾期扫描] 启动扫描完成，本次新标记逾期 0 条`、`[逾期扫描] 定时任务已启动，每 30 分钟执行一次`、WAR 部署 5,919 ms 完成。
  - 连接池：运行期 `Threads_connected=3`，`information_schema.PROCESSLIST` 中 `DB='lab_equipment'` 的连接 2 条（Sleep），与 `initialSize=2` 一致。
  - 访问日志：105 条 `lab_equipment` 请求（200×51、302×50、403×4、500×0）；4 条 403 依次为 `student` 直访 `/borrow/pending.jsp`、`/repair/allRepairs.jsp`、`/equipment/add.jsp`、`/admin/users.jsp`。
  - 审批/归还：申请后 `available=15` 不变 → 审批后 `status=1`、`available=14`、`notice(type=3)` 新增 → 重复审批被拒且库存仍 14 → 归还后 `status=3`、`available=15`；`quantity=999` 的审批提示「库存不足，无法通过审批」，记录、库存、通知均未变化（整单回滚）。
  - 逾期与催还：把 `borrow_record#10` 到期时间改到昨天后进入逾期页 → `status 1→4`、`remind_count 0→1`、新增 1 条 `notice(type=2)`，再次进入不重复；对记录 5 首次催还成功（`remind_count 0→1`、`last_remind_time=2026-12-30 10:53:02`），当日第二次被拒「今日已对该记录发送过催还提醒，请于明日再试」且 `remind_count` 仍为 1；对 `status=3` 记录催还提示「只有借用中或已逾期的记录才能催还」。
  - 报修状态机：TC-RP-01 ~ TC-RP-13 全部通过（0→1/2/3、1→2/3、终态拒绝、同状态拒绝、学生越权、GET 限制、报废联动 `available=0`、报废设备归还 `available` 保持 0、有未结束工单设备禁删、报废设备禁借）。
- **证据入库**：`docs/evidence/exp7/`（`build_output.txt`、`catalina_startup_pool.txt`、`tomcat_access_log_sample.txt`、`pool_check.sql.txt`、`README.md`）、`docs/evidence/demo/`（`approve_05_db_check.txt`、`remind_daily_limit.png`、`repair_state_matrix.md`）；`docs/部署验证材料.md` 新增第七节汇总并勾选留档清单，`approve_flow.mp4` 仍需本机人工录屏。
- **审查重点**：证据文件的数字与结论均来自当次命令输出或数据库查询结果；测试造数、端口差异（8081）、越权请求的 302→403.jsp 行为均已如实标注，未将「重定向到 403 页」写成 HTTP 403 状态码。


### 2026-12-30｜按课程第 3 版审查意见复核与整改

- **任务背景**：课程 AI 审查（第 3 版，基线 `eda6a80`）提出 5 项代码问题、2 项「未回应」与 3 条答辩准备建议，要求修改代码、实验报告与答辩材料（PPT、AI 使用说明、演示脚本）。
- **AI 建议**：逐条对照仓库真实路径复核；属实缺口改代码并运行期实测，不属实的在日志中给出证据位置，不按不存在的类名盲改。
- **审查与处置**（逐条复核表）：

| 审查意见 | 实际位置 | 复核结论 | 处置 |
|---|---|---|---|
| 逾期催还未做每日限催一次；升级脚本需补 `last_remind_time` | `BorrowServiceImpl#remind`（第 227-268 行，事务内 `findByIdForUpdate` 后 `isSameDay(last_remind_time, now)` 第 247-250 行、`isSameDay` 第 277-292 行）；`OverdueServiceImpl#scanOverdue` 第 60-65 行用 `NoticeDAO#existsRecent` 按天去重；`sql/upgrade_v2.sql` 第 46-49 行已有 `remind_count`、`last_remind_time` | **已实现，意见不属实**（引用的 `com.lab.equipment.controller.OverdueController` 不存在，实际在 `com.lab.service.impl`） | 不改业务代码；本次复测写入 `docs/evidence/demo/third_review_checks.txt` 第 3 节 |
| 报修改「已报废」未联动设备状态 | `RepairServiceImpl#updateStatus`（第 74-140 行）：行锁 → `canTransit` 状态机 → 目标 3 时 `equipment.setStatus(STATUS_SCRAPPED)`、`setAvailable(0)`（第 113-114 行）→ 工单与设备更新同事务（第 118、122 行） | **已实现，意见不属实**（意见所指第 134 行是 `catch` 回滚块） | 不改业务代码；本次复测 `third_review_checks.txt` 第 4 节：工单 3 `0→3`，设备 11 `status 0→2`、`available 3→0` |
| 导出 CSV 文件名格式不统一 | `ExportServlet#buildFileName`（原 `borrow_records_yyyyMMdd.csv` 与 `equipment_list_yyyyMMdd.csv` 前缀、粒度均不同） | **属实（真实缺口）** | 改为统一「模块_范围_时间戳.csv」（第 192-211 行）：模块 `borrow/equipment/overdue/trend/category`，范围 `admin` 或 `student_<用户名>`，时间戳 `yyyyMMddHHmmss`；新增 `safeUserToken`（第 214-230 行）过滤用户名非法字符后再拼文件名；`third_review_checks.txt` 第 1 节实测管理员 5 类、学生 2 类导出与 3 类 403 |
| 上传接口未校验文件类型白名单 | `UploadUtil` 本已有后缀白名单（第 40-42 行）+ `ImageIO.read` 解码（第 86 行）+ 2MB（第 61 行）+ 像素 4000（第 91 行）+ UUID 改名（第 101 行）；`UploadServlet` 第 34-39 行仅管理员 | **部分属实（已有实现，但白名单含实际无法解码的 `.webp`，容器上限 5MB 与工具类 2MB 不一致）** | 移除 `.webp`，白名单统一 `.jpg/.jpeg/.png/.gif`；`UploadServlet` `@MultipartConfig` 由 5MB 对齐为 `maxFileSize=2MB`、`maxRequestSize=2MB+64KB`；`equipment/add.jsp`、`edit.jsp` 的 `accept` 去 `image/webp`；`third_review_checks.txt` 第 2 节实测合法 PNG 成功、纯文本改名 `.png`/scriptlet 改名 `.png`/`.jsp` 原名均拒绝且 `/upload` 无残留、学生上传 403 |
| 部分 Service 仍直接抛 `SQLException` | `grep -rn "throws" src/main/java/com/lab/service` 无结果；各 `ServiceImpl` 只 `catch (SQLException)` 后回滚并包装为 `BusinessException`，DAO 统一 `DataAccessException` | **不属实** | 不改代码；证据见本文第二条 2026-12-28 复核表与 `docs/架构与数据库文档.md` 3.10 |
| 未回应：JSP 公共模板未提取 | `src/main/webapp/common/layout-top.jsp`、`layout-bottom.jsp`，16 个带侧栏业务 JSP 用 `<%@ include file=... %>` 静态包含 | **已处理** | 不重复改；文档与权限控制检查表已有说明 |
| 未回应：实验四至六报告未补交 | 8 份实验报告全部在库（`git ls-files "实验*.docx"`），含实验四、五、六 | **不属实** | 本次在实验四、五、六末尾各追加「附录：期末复核说明（2026-12-30）」，说明报告为当时 JavaEE 8 阶段记录、现实现已迁移 Jakarta EE 10 / Tomcat 11 / JDK 24，以仓库代码为准 |

- **代码与文档改动**：
  - `ExportServlet` 统一导出命名；`UploadUtil` 白名单收紧；`UploadServlet` 容器限制对齐；`equipment/add.jsp`、`edit.jsp` 的 `accept` 同步。
  - `docs/架构与数据库文档.md` v1.3：3.5 节补 `OverdueScanListener → scanAll() → ScheduledExecutorService → OverdueServiceImpl` 调用链（逐一标注行号），3.8 节补导出命名规范，第六章更新催还/报修条目。
  - `docs/部署验证材料.md`：新增 6.4「逾期扫描定时任务调用链（答辩演示用）」与第八节「第 3 版审查意见复核与补充实测」；实测证据 `docs/evidence/demo/third_review_checks.txt`。
  - 答辩材料同步：`答辩材料/答辩PPT/…pptx`（P4 D3 卡补实际类名调用链、P7 上传用例更新）、`演示脚本.docx`（新增逾期扫描调用链演示与报修联动/上传校验口播）、`AI使用情况说明.docx`（记录本轮 AI 复核与取舍）、`答辩演讲稿.docx`（Q4 导出权限陈述更新为当前实现并补调用链答法）。
- **验证证据**：`mvn -o -q -DskipTests clean package` 通过；隔离 Tomcat 11.0.20（8081）+ MySQL 8.0.46 运行期实测导出/上传/催还限频/报修报废联动，命令输出与 SQL 核对见 `third_review_checks.txt`；用例后重置演示库（借用 11、报修 3、通知 2）。答辩材料中 PPT 用 `slidep page replace` 更新并截图核对，docx 修改后重新打开校验文本（未运行期验证的录屏仍按第七节说明由本人录制）。
- **审查重点**：AI 生成的导出文件名拼接属于响应头输出，已限制为服务端白名单常量 + 清洗后的用户名 + 时间戳，不含任何用户可控的原始字符串；上传校验以「后缀白名单 + ImageIO 真实解码」为准，不依赖可伪造的 `Content-Type`。


---

## 三、AI 生成 SQL / JSP / 事务代码审查清单

以下清单是本人审查 AI 生成代码时的固定检查项，对应前文各条「审查与处置」：

### 3.1 SQL 片段审查重点

| # | 检查项 | 不合格写法（AI 常见） | 本项目正确写法与位置 |
|---|---|---|---|
| 1 | 是否使用 `PreparedStatement` / 占位符 | `"select * from equipment where eq_name like '%" + name + "%'"` | `BaseDAO.java` 第 49-75 行统一 `prepareStatement(sql)` + `setObject`；`LIKE CONCAT('%', ?, '%')` |
| 2 | 分页参数是否参数化 | `"limit " + page + ",10"` | `LIMIT ?, ?` 绑定偏移量与页大小，页码做正整数解析 |
| 3 | 外键 / 引用关系是否完备 | 认为「数据库没建外键就不用校验」 | 5 张表采用逻辑外键，不建物理外键；由 Service 校验引用完整性（如 `BorrowServiceImpl#apply` 第 84-96 行、`RepairServiceImpl#add` 第 48-51 行），ER 关系与逻辑外键在 `docs/架构与数据库文档.md` 4.2 节登记 |
| 4 | 事务边界是否完整 | 多条写 SQL 各自取连接、不开事务 | 同一业务方法内写操作共用 `DBUtil.beginTransaction()` 的连接，`commit` / 三个 `catch` 分支 `rollback` / `finally` 关闭，见 3.2 节 |
| 5 | 并发更新是否带条件/行锁 | 先查库存再无条件 `SET available = available - ?` | `SELECT ... FOR UPDATE` + `UPDATE ... WHERE available >= ?`（`EquipmentDAOImpl.java` 第 177 行）；归还 `LEAST(...)` 第 196 行 |
| 6 | 状态条件是否写进 SQL | 只在 Java 里判断状态，更新时不带状态条件 | 重复申请统计限定 `status IN (0,1,4)`（`existsActive`）；审批/归还/催还事务内重新检查状态 |
| 7 | NULL 与字符集 | 忽略 `setNull` 类型、未指定 `utf8mb4` | `BaseDAO.java` 第 61 行统一 `Types.VARCHAR`；DDL 全部 `utf8mb4`；连接串带 `characterEncoding=utf-8` |
| 8 | 增量脚本是否幂等 | 直接 `ALTER TABLE ADD COLUMN` / 重复 `INSERT` | `sql/upgrade_v2.sql` 用 `information_schema` 判断列/索引/数据是否存在后再执行 |

### 3.2 事务代码审查重点

1. **同一连接**：事务内所有 DAO 调用必须传入同一个 `Connection`（DAO 的 `Connection` 重载），禁止在事务方法里再调用无参 DAO 方法另取连接。
2. **异常全覆盖回滚**：`BusinessException`、`DataAccessException`、`SQLException`（以及 `RuntimeException`）均需 `rollback`，并在 `finally` 中归还连接；参考 `BorrowServiceImpl` 第 160-171 行。
3. **连接池归还状态**：事务连接设置过 `autoCommit=false` / 隔离级别，归还前必须恢复 `autoCommit=true`（`DBUtil.java` 第 262-278 行）。
4. **锁粒度与顺序**：只锁需要修改的借用记录行；批量扫描逐条加锁并在锁内复核状态，避免把已归还记录误置为逾期（`OverdueServiceImpl.java` 第 50-58 行）。
5. **去重放在事务内**：催还/逾期/到期提醒的「每日一次」判断与通知写入在同一事务内完成，避免并发重复写入（`BorrowServiceImpl#remind` 第 247-253 行、`OverdueServiceImpl` 第 61-65 行）。
6. **可预期的业务失败抛 `BusinessException`**，由 Servlet 转成 flash 提示；不可预期的数据库异常包装后抛业务异常并记录 `SEVERE` 日志。

### 3.3 JSP 片段审查重点

| # | 检查项 | 要求 |
|---|---|---|
| 1 | 禁止 scriptlet | 使用 JSTL `c:forEach` / `c:if` / `c:choose` 与 EL，AI 生成的 `<% %>` 一律改写 |
| 2 | 输出转义 | 动态文本用 `fn:escapeXml()` 或 `c:out`，避免 XSS |
| 3 | 权限不作为展示逻辑 | 按钮按 `${user.role == 1}` 隐藏只是体验优化；权限由 `LoginFilter` + Servlet 校验，管理端 JSP 即使被直接访问也返回 403（见 `docs/权限控制检查表.md`） |
| 4 | 写操作只用 POST 表单 | 审批、归还、催还、报修处理、删除均为 `<form method="post">`，不接受 GET 链接改状态 |
| 5 | 不信任隐藏域 | 隐藏域只传 `id` 等标识，服务端重新查询并校验归属/状态（如归还校验 `record.userId`） |
| 6 | 无数据时安全渲染 | 列表为空走 `c:otherwise` 空态，不直接对可能为 null 的属性调用方法 |

### 3.4 AI 生成 SQL 片段的标注示例

在向 AI 提问或采纳其 SQL 时，我会在提问/日志中注明审查点，例如：

```
请生成「查询某用户在某状态下借用记录分页」的 JDBC 代码，并按以下要求自查：
- 必须使用 PreparedStatement 占位符（含 LIKE 与 LIMIT 参数），不得拼接用户输入；
- 说明涉及的逻辑外键与需要 Service 校验的引用完整性（本项目无物理外键）；
- 说明是否需要事务、事务边界在哪里，是否使用 SELECT ... FOR UPDATE；
- 返回可注入 DAO 的 Connection 重载方法签名。
```

---

## 四、AI 使用原则（个人总结）

1. **先给约束，再让 AI 写代码**：把 JDK / Tomcat / Servlet 命名空间 / 是否允许框架等约束写在提示里，能显著减少无效建议。
2. **安全相关代码零信任**：SQL 拼接、密码硬编码、权限判断、文件上传、重定向路径，AI 给出的第一版一律按不可信处理，逐行审查并实测攻击用例。
3. **拒绝「为了跑通而破坏分层」**：如把 DAO 调用塞进 JSP、用 scriptlet 绕开 JSTL、在 Filter 里写库，这类建议即使能快速出效果也不采纳。
4. **报错先看栈，再问 AI**：AI 对异常的解释只能作为线索，版本冲突、类加载问题必须以日志与官方版本对应关系为准。
5. **所有改动必须可验证**：每次采纳 AI 代码后都经过编译、部署、浏览器操作与数据库查询四步确认，验证结果记入本日志。
6. **不把 AI 当作责任主体**：最终提交的代码与文档由本人负责，AI 生成的说明文档也逐条对照源码与脚本核对后才入库。
