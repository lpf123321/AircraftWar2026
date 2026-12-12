package edu.hitsz.server;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 管理等待队列和当前进行中的对局。
 *
 * <p>所有对局状态都通过本类的锁保护；网络发送放在锁外执行，
 * 避免某个客户端写阻塞时影响其他玩家。</p>
 */
final class MatchManager {

    private final Object lock = new Object();

    /** 等待匹配的客户端，按进入顺序配对。 */
    private final Deque<ClientSession> waiting = new ArrayDeque<>();
    private final Set<ClientSession> waitingSet = new HashSet<>();

    /** 客户端名称，JOIN 时记录。 */
    private final Map<ClientSession, String> names = new HashMap<>();

    /** 每个客户端当前所在的房间。 */
    private final Map<ClientSession, MatchRoom> rooms = new HashMap<>();

    /**
     * 处理 JOIN：第一个人进入等待队列，第二个人到达时创建房间。
     */
    void onJoin(ClientSession session, String rawName) {
        String name = normalizeName(rawName);
        MatchRoom roomToStart = null;

        synchronized (lock) {
            if (rooms.containsKey(session) || waitingSet.contains(session)) {
                session.send(error("already in match or waiting"));
                return;
            }

            names.put(session, name);

            if (waiting.isEmpty()) {
                waiting.addLast(session);
                waitingSet.add(session);
                session.send(message(Protocol.TYPE_WAITING));
                return;
            }

            ClientSession opponent = waiting.removeFirst();
            waitingSet.remove(opponent);
            String opponentName = names.getOrDefault(opponent, "玩家");

            roomToStart = new MatchRoom(opponent, opponentName, session, name);
            rooms.put(opponent, roomToStart);
            rooms.put(session, roomToStart);
        }

        // 发送 START 不持有 MatchManager 锁，避免网络写阻塞匹配线程。
        roomToStart.start();
    }

    /**
     * 处理分数变化：只转发给对手，不回发给发送者。
     */
    void onScore(ClientSession session, int score) {
        MatchRoom room;
        synchronized (lock) {
            room = rooms.get(session);
        }
        if (room == null) {
            session.send(error("not in match"));
            return;
        }
        room.updateScore(session, score);
    }

    /**
     * 处理玩家死亡；双方都死亡后由房间完成结算。
     */
    void onDead(ClientSession session, int score) {
        MatchRoom room;
        synchronized (lock) {
            room = rooms.get(session);
        }
        if (room == null) {
            session.send(error("not in match"));
            return;
        }

        boolean finished = room.markDead(session, score);
        if (finished) {
            synchronized (lock) {
                rooms.remove(room.player1());
                rooms.remove(room.player2());
                names.remove(room.player1());
                names.remove(room.player2());
            }
        }
    }

    /**
     * 主动 LEAVE：等待中的直接移除，对局中的通知对手后结束房间。
     */
    void onLeave(ClientSession session) {
        MatchRoom room;
        synchronized (lock) {
            names.remove(session);
            if (waitingSet.remove(session)) {
                waiting.remove(session);
                return;
            }
            room = rooms.remove(session);
            if (room != null) {
                rooms.remove(room.other(session));
            }
        }

        if (room != null) {
            room.opponentLeft(session);
        }
    }

    /**
     * 连接断开：与 LEAVE 类似，但不需要再给离开者发消息。
     */
    void onDisconnect(ClientSession session) {
        onLeave(session);
    }

    /**
     * 服务端停止时清空所有匹配状态。
     */
    void shutdown() {
        synchronized (lock) {
            waiting.clear();
            waitingSet.clear();
            names.clear();
            rooms.clear();
        }
    }

    private static String normalizeName(String rawName) {
        if (rawName == null) {
            return "玩家";
        }
        String name = rawName.trim();
        if (name.isEmpty()) {
            return "玩家";
        }
        return name.length() > 12 ? name.substring(0, 12) : name;
    }

    private static com.google.gson.JsonObject message(String type) {
        com.google.gson.JsonObject message = new com.google.gson.JsonObject();
        message.addProperty(Protocol.FIELD_TYPE, type);
        return message;
    }

    private static com.google.gson.JsonObject error(String text) {
        com.google.gson.JsonObject message = message(Protocol.TYPE_ERROR);
        message.addProperty(Protocol.FIELD_MESSAGE, text);
        return message;
    }
}
