package edu.hitsz.server;

import com.google.gson.JsonObject;

/**
 * 一场双人对局。
 *
 * <p>负责发送 START、转发 SCORE、通知对手死亡，以及双方死亡后的 RESULT。
 * 所有状态修改都使用本对象的锁，保证两个客户端线程同时上报时不会重复结算。</p>
 */
final class MatchRoom {

    private final ClientSession player1;
    private final ClientSession player2;
    private final String name1;
    private final String name2;
    /** 本局统一难度；服务端只会把同难度玩家放进同一房间。 */
    private final String difficulty;

    /** 当前分数，只有收到对应玩家新的 SCORE 才会变化。 */
    private int score1;
    private int score2;
    /** 玩家是否已死亡；死亡后忽略后续 SCORE。 */
    private boolean dead1;
    private boolean dead2;
    /** 防止 RESULT 重复发送。 */
    private boolean finished;

    MatchRoom(ClientSession player1, String name1,
              ClientSession player2, String name2, String difficulty) {
        this.player1 = player1;
        this.name1 = name1;
        this.player2 = player2;
        this.name2 = name2;
        this.difficulty = difficulty;
    }

    /**
     * 向双方发送 START，告知自己的编号和对手名称。
     */
    synchronized void start() {
        if (finished) {
            return;
        }
        sendStart(player1, 1, name2);
        sendStart(player2, 2, name1);
    }

    /**
     * 更新分数并转发给对手。
     */
    synchronized void updateScore(ClientSession from, int score) {
        if (finished) {
            return;
        }
        int normalized = Math.max(0, score);
        if (from == player1) {
            if (dead1) {
                return;
            }
            score1 = normalized;
            sendScore(player2, 1, score1);
        } else if (from == player2) {
            if (dead2) {
                return;
            }
            score2 = normalized;
            sendScore(player1, 2, score2);
        }
    }

    /**
     * 记录玩家死亡。
     *
     * @return 双方是否都已经死亡并完成结算
     */
    synchronized boolean markDead(ClientSession from, int score) {
        if (finished) {
            return false;
        }

        int normalized = Math.max(0, score);
        if (from == player1) {
            if (dead1) {
                return false;
            }
            dead1 = true;
            score1 = normalized;
            sendOpponentDead(player2, score1);
        } else if (from == player2) {
            if (dead2) {
                return false;
            }
            dead2 = true;
            score2 = normalized;
            sendOpponentDead(player1, score2);
        } else {
            return false;
        }

        if (dead1 && dead2) {
            finished = true;
            sendResult();
            return true;
        }
        return false;
    }

    /**
     * 对手主动离开或断线时通知另一方。
     */
    synchronized void opponentLeft(ClientSession from) {
        if (finished) {
            return;
        }
        finished = true;
        ClientSession other = other(from);
        if (other != null) {
            JsonObject message = message(Protocol.TYPE_OPPONENT_LEFT);
            other.send(message);
        }
    }

    ClientSession player1() {
        return player1;
    }

    ClientSession player2() {
        return player2;
    }

    ClientSession other(ClientSession session) {
        if (session == player1) {
            return player2;
        }
        if (session == player2) {
            return player1;
        }
        return null;
    }

    private void sendStart(ClientSession target, int player, String opponentName) {
        JsonObject message = message(Protocol.TYPE_START);
        message.addProperty(Protocol.FIELD_PLAYER, player);
        message.addProperty(Protocol.FIELD_OPPONENT, opponentName);
        message.addProperty(Protocol.FIELD_DIFFICULTY, difficulty);
        target.send(message);
    }

    private void sendScore(ClientSession target, int player, int score) {
        JsonObject message = message(Protocol.TYPE_SCORE);
        message.addProperty(Protocol.FIELD_PLAYER, player);
        message.addProperty(Protocol.FIELD_SCORE, score);
        target.send(message);
    }

    private void sendOpponentDead(ClientSession target, int score) {
        JsonObject message = message(Protocol.TYPE_OPPONENT_DEAD);
        message.addProperty(Protocol.FIELD_SCORE, score);
        target.send(message);
    }

    private void sendResult() {
        int winner;
        if (score1 > score2) {
            winner = 1;
        } else if (score2 > score1) {
            winner = 2;
        } else {
            winner = 0;
        }

        sendResult(player1, 1, score1, score2, winner);
        sendResult(player2, 2, score2, score1, winner);
    }

    private void sendResult(ClientSession target, int player,
                            int myScore, int opponentScore, int winner) {
        JsonObject message = message(Protocol.TYPE_RESULT);
        message.addProperty(Protocol.FIELD_WINNER, winner);
        message.addProperty(Protocol.FIELD_MY_SCORE, myScore);
        message.addProperty(Protocol.FIELD_OPPONENT_SCORE, opponentScore);
        message.addProperty(Protocol.FIELD_PLAYER, player);
        target.send(message);
    }

    private static JsonObject message(String type) {
        JsonObject message = new JsonObject();
        message.addProperty(Protocol.FIELD_TYPE, type);
        return message;
    }
}
