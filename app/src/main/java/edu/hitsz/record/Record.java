package edu.hitsz.record;

import java.io.Serializable;

public class Record implements Serializable {
    private long id;
    private String userName;
    private int score;
    private String time;

    public Record(String userName, int score, String time) {
        this(0L, userName, score, time);
    }

    public Record(long id, String userName, int score, String time) {
        this.id = id;
        this.userName = userName;
        this.score = score;
        this.time = time;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }
}
