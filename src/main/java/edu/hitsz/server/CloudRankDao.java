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
 * <p>数据库文件默认位于服务端工作目录下的 {@code cloud_rank.db}。</p>
 */
final class CloudRankDao {

    private static final String TABLE = "cloud_rank";

    private final String url;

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
