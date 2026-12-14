package edu.hitsz.server;

/**
 * 服务端和 Android 客户端共用的协议常量。
 *
 * <p>传输方式：TCP、UTF-8、一行一个 JSON 对象。换行符就是消息边界，
 * 因此发送端必须使用 {@code println} 语义。</p>
 */
public final class Protocol {

    private Protocol() {
    }

    public static final int VERSION = 1;

    // 消息类型
    public static final String TYPE_CONNECTED = "CONNECTED";
    public static final String TYPE_PING = "PING";
    public static final String TYPE_PONG = "PONG";
    public static final String TYPE_JOIN = "JOIN";
    public static final String TYPE_WAITING = "WAITING";
    public static final String TYPE_START = "START";
    public static final String TYPE_SCORE = "SCORE";
    public static final String TYPE_DEAD = "DEAD";
    public static final String TYPE_OPPONENT_DEAD = "OPPONENT_DEAD";
    public static final String TYPE_RESULT = "RESULT";
    public static final String TYPE_OPPONENT_LEFT = "OPPONENT_LEFT";
    public static final String TYPE_LEAVE = "LEAVE";
    public static final String TYPE_ERROR = "ERROR";

    // 公共字段
    public static final String FIELD_TYPE = "type";
    public static final String FIELD_VERSION = "version";
    public static final String FIELD_MESSAGE = "message";

    // 对局字段
    public static final String FIELD_PLAYER = "player";
    public static final String FIELD_OPPONENT = "opponent";
    public static final String FIELD_NAME = "name";
    public static final String FIELD_SCORE = "score";
    public static final String FIELD_DIFFICULTY = "difficulty";
    public static final String FIELD_WINNER = "winner";
    public static final String FIELD_MY_SCORE = "myScore";
    public static final String FIELD_OPPONENT_SCORE = "opponentScore";
}
