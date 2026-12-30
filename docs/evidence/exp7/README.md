# 实验七 部署验证运行期证据（exp7）

> 采集时间：2026-12-30 10:50 ~ 11:02（GMT+8）
> 采集方式：在本地启动 MySQL 8 与独立的 Tomcat 11 实例，按 `docs/部署验证材料.md` 第 5 节步骤部署 `target/lab_equipment.war`，用 `curl` / 浏览器实际访问并留档。
> 说明：仓库不预置伪造日志或截图，以下文件均为本次真实运行的输出。

## 一、环境版本

| 组件 | 版本 / 路径 |
|---|---|
| 操作系统 | Windows 11（10.0，amd64） |
| JDK | Oracle JDK 24（`D:\JavaSY\Java\jdk-24`，`24+36-3646`） |
| Maven | Apache Maven 3.9.14（离线仓库 `D:\JavaSY\maven_repository`） |
| Tomcat | Apache Tomcat 11.0.20（`D:\JavaSY\apache-tomcat-11.0.20`） |
| MySQL | MySQL 8.0.46（`127.0.0.1:3306`） |
| 连接池 | Druid 1.2.16（`initialSize=2` / `minIdle=2` / `maxActive=10` / `maxWait=5000ms`） |
| JDBC 驱动 | mysql-connector-j 8.0.33 |
| 应用端口 | `http://localhost:8081/lab_equipment/` |

> 端口说明：本机 8080 端口已被 IntelliJ IDEA 启动的另一个课程项目（根上下文 `/`）占用。为不干扰该进程，本次为验证单独创建了隔离的 `CATALINA_BASE`（`%TEMP%` 外的临时目录，仅替换 `conf/server.xml` 中的端口为 8081/8006/8444），WAR 与数据库均与仓库、文档一致。部署到 8080 只需将 WAR 放入常规 `webapps` 即可，无需改动代码。

## 二、执行过程

1. `mvn -o -DskipTests clean package` → `target/lab_equipment.war`（19,416,682 字节，BUILD SUCCESS）。
2. 用 `sql/lab_equipment.sql` 重建演示库（脚本会 DROP 并重建 5 张表与演示数据）。
3. 将 WAR 复制到隔离实例的 `webapps/`，启动 Tomcat 11，启动日志见 `catalina_startup_pool.txt`：
   - `Druid 连接池已创建：url=jdbc:mysql://127.0.0.1:3306/lab_equipment...，maxActive=10`
   - `{dataSource-1} inited`
   - `[逾期扫描] 启动扫描完成，本次新标记逾期 0 条`
   - `[逾期扫描] 定时任务已启动，每 30 分钟执行一次`
   - `lab_equipment.war 的部署已在[5,919]ms内完成`
4. 以 `admin` / `student` 两个演示账号走通：登录 → 学生申请借用 → 管理员审批 → 重复审批兜底 → 学生归还 → 逾期台账自动扫描 → 人工催还（首次成功、当日二次被拒）→ 报修工单流转（见 `../demo/repair_state_matrix.md`）→ 越权访问拦截（4 次 403）。
5. 应用运行中查询连接数，见 `pool_check.sql.txt`：`Threads_connected=3`，`information_schema.PROCESSLIST` 中 `DB='lab_equipment'` 的连接为 2 条（Sleep），与 `initialSize=2` 一致。
6. 全部用例执行完后，再次用 `sql/lab_equipment.sql` 将数据库恢复为干净演示库（11 条借用、3 条报修、2 条通知）。

## 三、文件清单

| 文件 | 内容 |
|---|---|
| `build_output.txt` | `mvn clean package` 完整输出、WAR 体积、`jar tf` 关键条目（`web.xml`、`LoginServlet.class`、`druid-1.2.16.jar`、`mysql-connector-j-8.0.33.jar`、`OverdueScanListener.class`、`borrow/overdue.jsp`） |
| `catalina_startup_pool.txt` | Tomcat 11 启动日志（JDK/版本信息、WAR 部署、Druid 连接池初始化、逾期扫描启动与定时任务） |
| `tomcat_access_log_sample.txt` | 当天 `localhost_access_log.2026-12-30.txt` 中全部 `lab_equipment` 请求，共 105 条：200 × 51、302 × 50、403 × 4、500 × 0 |
| `pool_check.sql.txt` | 运行期 `SHOW STATUS LIKE 'Threads_connected'`、`information_schema.PROCESSLIST` 查询结果 |
| `../demo/approve_05_db_check.txt` | 审批 / 归还流程的页面提示与数据库核对 SQL 真实输出 |
| `../demo/remind_daily_limit.png` | 同一逾期记录当日第二次催还被拒的页面截图（含绿色首次成功提示与红色拒绝提示） |
| `../demo/repair_state_matrix.md` | 报修状态机 13 条用例实测结果与 SQL 输出 |

## 四、结论

- 构建、部署、连接池初始化、逾期扫描定时任务均按预期启动，无 `SEVERE` 启动异常。
- 关键业务流程（申请、审批、归还、逾期扫描、催还限频、报修状态机、越权拦截）在真实 MySQL + Tomcat 环境下全部通过，访问日志无 500。
- 遗留项：`docs/evidence/demo/approve_flow.mp4` 屏幕录像需本机人工旁白录制（Win + G 或 OBS，分镜见 `docs/部署验证材料.md` 6.1），本次未由脚本生成。
