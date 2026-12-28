package com.lab.util;

import com.alibaba.druid.pool.DruidDataSource;
import com.lab.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 数据库连接工具类（基于 Druid 连接池）。
 *
 * <p>配置优先级（高 → 低）：
 * <ol>
 *   <li>JVM 系统属性 {@code lab.db.url} / {@code lab.db.username} / {@code lab.db.password} /
 *       {@code lab.db.driver}，以及连接池参数 {@code lab.db.pool.*}（适合多环境切换与临时覆盖）</li>
 *   <li>classpath 下的 {@code db.properties}（键：jdbc.driver / jdbc.url / jdbc.username /
 *       jdbc.password，连接池键：druid.initialSize / druid.minIdle / druid.maxActive / druid.maxWait）</li>
 *   <li>代码内硬编码兜底值（仅用于配置文件缺失场景）</li>
 * </ol>
 *
 * <p>连接池参数默认值：initialSize=2、minIdle=2、maxActive=10、maxWait=5000ms，
 * 空闲连接通过 {@code SELECT 1} 做有效性检测。
 *
 * <p>同时提供轻量事务支持：Service 层通过 {@link #beginTransaction()} 拿到
 * autoCommit=false 的连接，DAO 层提供接收 {@link Connection} 的重载方法参与同一事务；
 * 事务结束由 {@link #commit(Connection)} / {@link #rollback(Connection)} 与
 * {@link #closeQuietly(Connection)} 统一处理，连接归还连接池前会恢复 autoCommit。
 */
public final class DBUtil {

    private static final Logger LOGGER = Logger.getLogger(DBUtil.class.getName());

    private static final String CONFIG_FILE = "db.properties";

    /** 硬编码兜底：驱动。 */
    private static final String FALLBACK_DRIVER = "com.mysql.cj.jdbc.Driver";

    /** 硬编码兜底：URL。 */
    private static final String FALLBACK_URL =
            "jdbc:mysql://localhost:3306/lab_equipment?useUnicode=true&characterEncoding=UTF-8"
                    + "&serverTimezone=Asia/Shanghai&useSSL=false";

    /** 硬编码兜底：用户名。 */
    private static final String FALLBACK_USER = "root";

    /** 硬编码兜底：密码（正常情况以 db.properties 或系统属性为准）。 */
    private static final String FALLBACK_PASSWORD = "root";

    /** 连接池默认参数。 */
    private static final int DEFAULT_INITIAL_SIZE = 2;
    private static final int DEFAULT_MIN_IDLE = 2;
    private static final int DEFAULT_MAX_ACTIVE = 10;
    private static final long DEFAULT_MAX_WAIT_MILLIS = 5000L;

    private static final Properties CONFIG = new Properties();

    /** 连接池单例，延迟初始化（首次获取连接时创建，避免类加载阶段访问数据库）。 */
    private static volatile DruidDataSource dataSource;

    static {
        loadConfig();
        try {
            Class.forName(resolveDriver());
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "MySQL 驱动加载失败，请检查依赖中是否包含 mysql-connector-j", e);
        }
    }

    private DBUtil() {
    }

    /**
     * 加载 classpath 下的 db.properties。
     */
    private static void loadConfig() {
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                LOGGER.warning("未找到 classpath:" + CONFIG_FILE + "，将使用硬编码兜底配置");
                return;
            }
            CONFIG.load(in);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "读取 " + CONFIG_FILE + " 失败，将使用硬编码兜底配置", e);
        }
    }

    /**
     * 读取配置：优先级为 系统属性 &gt; db.properties &gt; 兜底常量。
     *
     * @param propKey  db.properties 中的键
     * @param sysKey   系统属性键
     * @param fallback 兜底值
     * @return 解析后的配置值
     */
    private static String resolve(String propKey, String sysKey, String fallback) {
        String sysValue = System.getProperty(sysKey);
        if (sysValue != null && !sysValue.trim().isEmpty()) {
            return sysValue.trim();
        }
        String value = CONFIG.getProperty(propKey);
        if (value != null && !value.trim().isEmpty()) {
            return value.trim();
        }
        return fallback;
    }

    private static String resolveDriver() {
        return resolve("jdbc.driver", "lab.db.driver", FALLBACK_DRIVER);
    }

    private static String resolveUrl() {
        return resolve("jdbc.url", "lab.db.url", FALLBACK_URL);
    }

    private static String resolveUser() {
        return resolve("jdbc.username", "lab.db.username", FALLBACK_USER);
    }

    private static String resolvePassword() {
        return resolve("jdbc.password", "lab.db.password", FALLBACK_PASSWORD);
    }

    /**
     * 解析整数型配置，非法值回退默认值。
     */
    private static int resolveInt(String propKey, String sysKey, int fallback) {
        try {
            return Integer.parseInt(resolve(propKey, sysKey, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            LOGGER.warning("配置项 " + propKey + " 不是合法整数，使用默认值 " + fallback);
            return fallback;
        }
    }

    /**
     * 解析长整数型配置，非法值回退默认值。
     */
    private static long resolveLong(String propKey, String sysKey, long fallback) {
        try {
            return Long.parseLong(resolve(propKey, sysKey, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            LOGGER.warning("配置项 " + propKey + " 不是合法整数，使用默认值 " + fallback);
            return fallback;
        }
    }

    /**
     * 获取连接池单例（双重检查锁，延迟创建）。
     *
     * @return Druid 连接池
     */
    public static DruidDataSource getDataSource() {
        DruidDataSource ds = dataSource;
        if (ds != null) {
            return ds;
        }
        synchronized (DBUtil.class) {
            if (dataSource == null) {
                DruidDataSource created = new DruidDataSource();
                created.setDriverClassName(resolveDriver());
                created.setUrl(resolveUrl());
                created.setUsername(resolveUser());
                created.setPassword(resolvePassword());
                created.setInitialSize(resolveInt("druid.initialSize", "lab.db.pool.initialSize",
                        DEFAULT_INITIAL_SIZE));
                created.setMinIdle(resolveInt("druid.minIdle", "lab.db.pool.minIdle", DEFAULT_MIN_IDLE));
                created.setMaxActive(resolveInt("druid.maxActive", "lab.db.pool.maxActive",
                        DEFAULT_MAX_ACTIVE));
                created.setMaxWait(resolveLong("druid.maxWait", "lab.db.pool.maxWait",
                        DEFAULT_MAX_WAIT_MILLIS));
                created.setValidationQuery("SELECT 1");
                created.setTestWhileIdle(true);
                created.setTestOnBorrow(false);
                created.setBreakAfterAcquireFailure(false);
                dataSource = created;
                LOGGER.info("Druid 连接池已创建：url=" + resolveUrl()
                        + "，maxActive=" + created.getMaxActive());
            }
            return dataSource;
        }
    }

    /**
     * 从连接池获取一条数据库连接（自动提交）。
     *
     * <p>失败时返回 null（保持与历史代码兼容），异常写入日志，不再向控制台打印噪音日志。
     *
     * @return 数据库连接，失败返回 null
     */
    public static Connection getConnection() {
        try {
            return getDataSource().getConnection();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "获取数据库连接失败，请检查 db.properties 配置与 MySQL 服务状态", e);
            return null;
        }
    }

    /**
     * 开启事务：从连接池借出一条连接并设置为 autoCommit=false、隔离级别 READ_COMMITTED。
     *
     * @return 事务连接
     * @throws SQLException 获取连接或设置事务属性失败
     */
    public static Connection beginTransaction() throws SQLException {
        Connection conn = getDataSource().getConnection();
        try {
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        } catch (SQLException e) {
            closeQuietly(conn);
            throw e;
        }
        return conn;
    }

    /**
     * 提交事务。
     *
     * @param conn 事务连接
     */
    public static void commit(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.commit();
        } catch (SQLException e) {
            throw new DataAccessException("事务提交失败", e);
        }
    }

    /**
     * 回滚事务（不抛异常，保证 finally 中可安全调用）。
     *
     * @param conn 事务连接
     */
    public static void rollback(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "事务回滚失败", e);
        }
    }

    /**
     * 静默关闭连接并归还连接池；归还前恢复 autoCommit=true，避免下一位借用者拿到
     * 仍是事务模式的连接。
     *
     * @param conn 连接
     */
    public static void closeQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
            conn.close();
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "关闭数据库连接失败", e);
        }
    }

    /**
     * 关闭 Statement 与 Connection（事务连接请改用 {@link #closeQuietly(Connection)}）。
     *
     * @param conn 连接
     * @param stmt Statement / PreparedStatement
     */
    public static void close(Connection conn, Statement stmt) {
        closeQuietly(stmt);
        closeQuietly(conn);
    }

    /**
     * 关闭 ResultSet、Statement 与 Connection。
     *
     * @param conn 连接
     * @param stmt Statement / PreparedStatement
     * @param rs   结果集
     */
    public static void close(Connection conn, Statement stmt, ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "关闭 ResultSet 失败", e);
            }
        }
        close(conn, stmt);
    }

    /**
     * 静默关闭 Statement。
     *
     * @param stmt Statement / PreparedStatement
     */
    public static void closeQuietly(Statement stmt) {
        if (stmt == null) {
            return;
        }
        try {
            stmt.close();
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "关闭 Statement 失败", e);
        }
    }

    /**
     * 手动测试数据库连通性。
     *
     * @param args 运行参数（未使用）
     */
    public static void main(String[] args) {
        Connection conn = getConnection();
        LOGGER.info("数据库连接测试结果：" + (conn != null ? "成功" : "失败"));
        closeQuietly(conn);
        if (dataSource != null) {
            dataSource.close();
        }
    }
}
