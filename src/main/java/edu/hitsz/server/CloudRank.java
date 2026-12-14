package edu.hitsz.server;

/**
 * 云排行榜的一条记录。
 *
 * <p>id 来自 SQLite 的 _id；查询时返回给客户端和管理脚本，
 * 管理脚本可以据此精确删除某一条记录。</p>
 */
public final class CloudRank {

    private long id;
    private String name;
    private int score;
    private String difficulty;
    private String time;

    public CloudRank() {
    }

    public CloudRank(String name, int score, String difficulty, String time) {
        this(0L, name, score, difficulty, time);
    }

    public CloudRank(long id, String name, int score,
                     String difficulty, String time) {
        this.id = id;
        this.name = name;
        this.score = score;
        this.difficulty = difficulty;
        this.time = time;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }
}
