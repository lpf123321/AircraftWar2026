package edu.hitsz.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 云排行榜的服务端 SQLite 数据访问对象。
 *
 * <p>数据库默认位于服务端工作目录的 {@code cloud_rank.db}。
 * 每次操作都新建连接并在 try-with-resources 中关闭，
 * 避免多个 HTTP 线程共享同一个 Connection。</p>
 */
final class CloudRankDao {

    private static final String TABLE = "cloud_rank";

    private final String url;

    /**
     * 打开/创建数据库并确保表存在。
     * 服务端第一次启动时表不存在，CREATE TABLE IF NOT EXISTS 会自动建表。
     */
    CloudRankDao(String databaseFile) throws SQLException {
        this.url = "jdbc:sqlite:" + databaseFile;
        init();
    }

    private void init() throws SQLException {
        try (Connection connection = open();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                            + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                            + "name TEXT NOT NULL,"
                            + "score INTEGER NOT NULL,"
                            + "difficulty TEXT NOT NULL,"
                            + "time TEXT NOT NULL)");
        }
    }

    void insert(CloudRank rank) throws SQLException {
        String sql = "INSERT INTO " + TABLE
                + " (name, score, difficulty, time) VALUES (?, ?, ?, ?)";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, rank.getName());
            statement.setInt(2, rank.getScore());
            statement.setString(3, rank.getDifficulty());
            statement.setString(4, rank.getTime());
            statement.executeUpdate();
        }
    }

    /**
     * 查询榜单：难度可选，分数从高到低，最多返回 limit 条。
     * 返回对象包含数据库主键 id，管理脚本可以按 id 删除。
     */
    List<CloudRank> query(String difficulty, int limit) throws SQLException {
        String sql;
        if (difficulty == null || difficulty.isEmpty()) {
            sql = "SELECT _id, name, score, difficulty, time FROM " + TABLE
                    + " ORDER BY score DESC LIMIT ?";
        } else {
            sql = "SELECT _id, name, score, difficulty, time FROM " + TABLE
                    + " WHERE difficulty = ? ORDER BY score DESC LIMIT ?";
        }

        List<CloudRank> result = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            int index = 1;
            if (difficulty != null && !difficulty.isEmpty()) {
                statement.setString(index++, difficulty);
            }
            statement.setInt(index, limit);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(new CloudRank(
                            resultSet.getLong("_id"),
                            resultSet.getString("name"),
                            resultSet.getInt("score"),
                            resultSet.getString("difficulty"),
                            resultSet.getString("time")));
                }
            }
        }
        return result;
    }

    /**
     * 清空全部或指定难度的记录，返回实际删除条数。
     */
    int clear(String difficulty) throws SQLException {
        String sql;
        if (difficulty == null || difficulty.isEmpty()) {
            sql = "DELETE FROM " + TABLE;
        } else {
            sql = "DELETE FROM " + TABLE + " WHERE difficulty = ?";
        }
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (difficulty != null && !difficulty.isEmpty()) {
                statement.setString(1, difficulty);
            }
            return statement.executeUpdate();
        }
    }

    /**
     * 按 SQLite 主键删除单条记录，返回实际删除条数（0 或 1）。
     */
    int deleteById(long id) throws SQLException {
        String sql = "DELETE FROM " + TABLE + " WHERE _id = ?";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url);
    }
}
