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
 * <p>不同难度分别排队，只有相同难度的两名玩家才会配对。
 * 所有对局状态都通过本类的锁保护；网络发送放在锁外执行。</p>
 */
final class MatchManager {

    private final Object lock = new Object();

    /**
     * 按难度分组的等待队列。
     * 例如 EASY 队列只放选了简单的玩家，避免不同难度被错误配对。
     */
    private final Map<String, Deque<ClientSession>> waitingByDifficulty = new HashMap<>();
    private final Set<ClientSession> waitingSet = new HashSet<>();

    /** 客户端名称和选择的难度，JOIN 时记录。 */
    private final Map<ClientSession, String> names = new HashMap<>();
    private final Map<ClientSession, String> difficulties = new HashMap<>();

    /** 每个客户端当前所在的房间；不在对局中的客户端不在此表。 */
    private final Map<ClientSession, MatchRoom> rooms = new HashMap<>();

    /**
     * 处理 JOIN：进入对应难度的等待队列，同难度凑齐两人后创建房间。
     *
     * <p>状态修改在 lock 内完成；房间的 START 发送放在锁外，
     * 防止某个客户端网络慢时阻塞其他玩家匹配。</p>
     */
    void onJoin(ClientSession session, String rawName, String rawDifficulty) {
        String name = normalizeName(rawName);
        String difficulty = normalizeDifficulty(rawDifficulty);
        MatchRoom roomToStart = null;

        synchronized (lock) {
            if (rooms.containsKey(session) || waitingSet.contains(session)) {
                session.send(error("already in match or waiting"));
                return;
            }

            names.put(session, name);
            difficulties.put(session, difficulty);

            Deque<ClientSession> waiting = waitingByDifficulty.computeIfAbsent(
                    difficulty, key -> new ArrayDeque<>());
            if (waiting.isEmpty()) {
                waiting.addLast(session);
                waitingSet.add(session);
                com.google.gson.JsonObject waitingMessage = message(Protocol.TYPE_WAITING);
                waitingMessage.addProperty(Protocol.FIELD_DIFFICULTY, difficulty);
                session.send(waitingMessage);
                return;
            }

            ClientSession opponent = waiting.removeFirst();
            waitingSet.remove(opponent);
            String opponentName = names.getOrDefault(opponent, "玩家");

            // 两个客户端都已经拿到同一个 difficulty，创建房间时一并保存。
            roomToStart = new MatchRoom(
                    opponent, opponentName, session, name, difficulty);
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
                removeFromRoom(room.player1());
                removeFromRoom(room.player2());
            }
        }
    }

    /**
     * 主动 LEAVE：等待中的直接移除，对局中的通知对手后结束房间。
     */
    void onLeave(ClientSession session) {
        MatchRoom room;
        synchronized (lock) {
            String difficulty = difficulties.remove(session);
            names.remove(session);

            if (waitingSet.remove(session)) {
                Deque<ClientSession> waiting = waitingByDifficulty.get(difficulty);
                if (waiting != null) {
                    waiting.remove(session);
                    if (waiting.isEmpty()) {
                        waitingByDifficulty.remove(difficulty);
                    }
                }
                return;
            }

            room = rooms.remove(session);
            if (room != null) {
                removeFromRoom(room.other(session));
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
            waitingByDifficulty.clear();
            waitingSet.clear();
            names.clear();
            difficulties.clear();
            rooms.clear();
        }
    }

    private void removeFromRoom(ClientSession session) {
        if (session == null) {
            return;
        }
        rooms.remove(session);
        names.remove(session);
        difficulties.remove(session);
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

    private static String normalizeDifficulty(String rawDifficulty) {
        if (rawDifficulty == null) {
            return "NORMAL";
        }
        String difficulty = rawDifficulty.trim().toUpperCase();
        if ("EASY".equals(difficulty)
                || "NORMAL".equals(difficulty)
                || "HARD".equals(difficulty)) {
            return difficulty;
        }
        return "NORMAL";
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
