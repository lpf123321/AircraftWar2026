package edu.hitsz.cloud;

/**
 * 云排行榜的一条记录。
 */
public final class CloudRecord {

    private final String name;
    private final int score;
    private final String difficulty;
    private final String time;

    public CloudRecord(String name, int score, String difficulty, String time) {
        this.name = name;
        this.score = score;
        this.difficulty = difficulty;
        this.time = time;
    }

    public String getName() {
        return name;
    }

    public int getScore() {
        return score;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getTime() {
        return time;
    }
}
