package edu.hitsz.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 联机对战 Socket 客户端，负责所有网络 I/O。
 *
 * <p>线程模型：</p>
 * <pre>
 * 连接线程：new Socket → 建立连接 → 启动读写线程
 * 读线程  ：readLine → JSON 解析 → 主线程 Handler 回调
 * 写线程  ：从 outbound 队列取消息 → println 发一行 JSON
 * 主线程  ：只执行 Listener 回调，不直接做网络操作
 * </pre>
 *
 * <p>sendScore/sendDead 只把字符串放进队列，不会阻塞游戏线程。</p>
 */
public final class GameClient {

    private static final String TAG = "GameClient";
    private static final int CONNECT_TIMEOUT_MS = 5000;

    /**
     * 网络事件回调，全部在主线程执行。
     * Activity 可以放心在这里更新 TextView、弹窗或启动游戏。
     */
    public interface Listener {
        void onConnected();

        void onWaiting(String difficulty);

        void onStart(int player, String opponent, String difficulty);

        void onScore(int player, int score);

        void onOpponentDead(int score);

        void onResult(int winner, int myScore, int opponentScore);

        void onOpponentLeft();

        void onError(String message);

        void onDisconnected();
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    /** 串行发送队列：游戏线程只入队，真正的 Socket 写由 writer 线程完成。 */
    private final LinkedBlockingQueue<String> outbound = new LinkedBlockingQueue<>();
    /** 防止重复 connect。 */
    private final AtomicBoolean started = new AtomicBoolean(false);
    /** 连接、线程和 Socket 的关闭标志。 */
    private final AtomicBoolean closed = new AtomicBoolean(false);
    /** 保证 CONNECTED/断开回调只通知一次。 */
    private final AtomicBoolean connectedNotified = new AtomicBoolean(false);
    private final AtomicBoolean disconnectedNotified = new AtomicBoolean(false);

    private volatile Listener listener;
    private volatile Socket socket;
    private volatile BufferedReader reader;
    private volatile PrintWriter writer;

    /** 三个后台线程：建连、读消息、写消息。 */
    private Thread connectThread;
    private Thread readerThread;
    private Thread writerThread;

    /** JOIN 时使用的名字和难度。 */
    private String playerName = NetworkConfig.DEFAULT_NAME;
    private String difficulty = NetworkConfig.DEFAULT_DIFFICULTY;

    /**
     * 建立连接并等待服务端 CONNECTED 后自动发送 JOIN。
     * host/port/name/difficulty 会保存到本对象，JOIN 时一起发送。
     */
    public void connect(String host, int port, String name,
                        String difficulty, Listener listener) {
        if (!started.compareAndSet(false, true)) {
            listener.onError("客户端已经启动");
            return;
        }

        this.listener = listener;
        this.playerName = (name == null || name.trim().isEmpty())
                ? NetworkConfig.DEFAULT_NAME : name.trim();
        this.difficulty = (difficulty == null || difficulty.trim().isEmpty())
                ? NetworkConfig.DEFAULT_DIFFICULTY : difficulty.trim();

        connectThread = new Thread(() -> connectInternal(host, port), "pvp-connect");
        connectThread.setDaemon(true);
        connectThread.start();
    }

    /**
     * 连接线程：建连成功后启动读写线程。
     * 注意不能在这之后主动 join，否则会阻塞网络回调。
     */
    private void connectInternal(String host, int port) {
        Socket newSocket = null;
        try {
            newSocket = new Socket();
            newSocket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            if (closed.get()) {
                closeQuietly(newSocket);
                return;
            }
            newSocket.setTcpNoDelay(true);
            socket = newSocket;

            reader = new BufferedReader(new InputStreamReader(
                    newSocket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new BufferedWriter(new OutputStreamWriter(
                    newSocket.getOutputStream(), StandardCharsets.UTF_8)), true);

            writerThread = new Thread(this::writeLoop, "pvp-writer");
            writerThread.setDaemon(true);
            writerThread.start();

            readerThread = new Thread(this::readLoop, "pvp-reader");
            readerThread.setDaemon(true);
            readerThread.start();
        } catch (IOException e) {
            closeQuietly(newSocket);
            if (!closed.get()) {
                notifyError("连接失败：" + e.getMessage());
                closeInternal();
            }
        }
    }

    /**
     * 读线程：阻塞 readLine，一行就是一条完整 JSON。
     * 收到 CONNECTED 后才发送 JOIN，确保协议握手已经完成。
     */
    private void readLoop() {
        try {
            String line;
            while (!closed.get() && (line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    handleMessage(line);
                }
            }
        } catch (IOException e) {
            if (!closed.get()) {
                Log.w(TAG, "读取服务器消息失败: " + e.getMessage());
            }
        } finally {
            if (!closed.get()) {
                notifyDisconnected();
                closeInternal();
            }
        }
    }

    /**
     * 写线程：从队列取一行 JSON 并发送。
     * 队列为空时最多等待 500ms，以便及时响应 close()。
     */
    private void writeLoop() {
        while (!closed.get()) {
            String line;
            try {
                line = outbound.poll(500, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            if (line == null) {
                continue;
            }

            PrintWriter current = writer;
            if (current == null) {
                break;
            }
            current.println(line);
            if (current.checkError()) {
                if (!closed.get()) {
                    notifyDisconnected();
                    closeInternal();
                }
                break;
            }
        }
    }

    private void handleMessage(String line) {
        try {
            JSONObject message = new JSONObject(line);
            String type = message.optString(PvpProtocol.FIELD_TYPE, "");
            switch (type) {
                case PvpProtocol.TYPE_CONNECTED:
                    if (connectedNotified.compareAndSet(false, true)) {
                        notifyConnected();
                        sendJoin();
                    }
                    break;
                case PvpProtocol.TYPE_WAITING:
                    notifyWaiting(message.optString(PvpProtocol.FIELD_DIFFICULTY,
                            NetworkConfig.DEFAULT_DIFFICULTY));
                    break;
                case PvpProtocol.TYPE_START:
                    notifyStart(
                            message.optInt(PvpProtocol.FIELD_PLAYER, 0),
                            message.optString(PvpProtocol.FIELD_OPPONENT, ""),
                            message.optString(PvpProtocol.FIELD_DIFFICULTY,
                                    NetworkConfig.DEFAULT_DIFFICULTY));
                    break;
                case PvpProtocol.TYPE_SCORE:
                    notifyScore(
                            message.optInt(PvpProtocol.FIELD_PLAYER, 0),
                            message.optInt(PvpProtocol.FIELD_SCORE, 0));
                    break;
                case PvpProtocol.TYPE_OPPONENT_DEAD:
                    notifyOpponentDead(message.optInt(PvpProtocol.FIELD_SCORE, 0));
                    break;
                case PvpProtocol.TYPE_RESULT:
                    notifyResult(
                            message.optInt(PvpProtocol.FIELD_WINNER, 0),
                            message.optInt(PvpProtocol.FIELD_MY_SCORE, 0),
                            message.optInt(PvpProtocol.FIELD_OPPONENT_SCORE, 0));
                    break;
                case PvpProtocol.TYPE_OPPONENT_LEFT:
                    notifyOpponentLeft();
                    break;
                case PvpProtocol.TYPE_ERROR:
                    notifyError(message.optString(PvpProtocol.FIELD_MESSAGE, "服务器错误"));
                    break;
                default:
                    Log.w(TAG, "未知消息类型: " + type);
                    break;
            }
        } catch (JSONException e) {
            Log.w(TAG, "服务器消息不是合法 JSON: " + line);
        }
    }

    private void sendJoin() {
        try {
            JSONObject message = new JSONObject();
            message.put(PvpProtocol.FIELD_TYPE, PvpProtocol.TYPE_JOIN);
            message.put(PvpProtocol.FIELD_NAME, playerName);
            message.put(PvpProtocol.FIELD_DIFFICULTY, difficulty);
            send(message);
        } catch (JSONException e) {
            Log.e(TAG, "构造 JOIN 消息失败", e);
        }
    }

    /**
     * 上报当前分数，供下一步的联机游戏使用。
     */
    public void sendScore(int score) {
        try {
            JSONObject message = new JSONObject();
            message.put(PvpProtocol.FIELD_TYPE, PvpProtocol.TYPE_SCORE);
            message.put(PvpProtocol.FIELD_SCORE, Math.max(0, score));
            send(message);
        } catch (JSONException e) {
            Log.e(TAG, "构造 SCORE 消息失败", e);
        }
    }

    /**
     * 上报死亡和最终分数。
     */
    public void sendDead(int score) {
        try {
            JSONObject message = new JSONObject();
            message.put(PvpProtocol.FIELD_TYPE, PvpProtocol.TYPE_DEAD);
            message.put(PvpProtocol.FIELD_SCORE, Math.max(0, score));
            send(message);
        } catch (JSONException e) {
            Log.e(TAG, "构造 DEAD 消息失败", e);
        }
    }

    /**
     * 主动离开当前对局。
     */
    public void sendLeave() {
        try {
            JSONObject message = new JSONObject();
            message.put(PvpProtocol.FIELD_TYPE, PvpProtocol.TYPE_LEAVE);
            send(message);
        } catch (JSONException e) {
            Log.e(TAG, "构造 LEAVE 消息失败", e);
        }
    }

    private void send(JSONObject message) {
        if (!closed.get()) {
            outbound.offer(message.toString());
        }
    }

    /**
     * 关闭客户端。连接、读写线程会因 Socket 关闭而退出。
     */
    public void close() {
        closeInternal();
    }

    private void closeInternal() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        closeQuietly(socket);
        socket = null;
        if (writerThread != null) {
            writerThread.interrupt();
        }
        if (readerThread != null) {
            readerThread.interrupt();
        }
    }

    private static void closeQuietly(Socket target) {
        if (target != null) {
            try {
                target.close();
            } catch (IOException e) {
                Log.w(TAG, "关闭 Socket 失败: " + e.getMessage());
            }
        }
    }

    private void notifyConnected() {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(current::onConnected);
        }
    }

    private void notifyWaiting(String difficulty) {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(() -> current.onWaiting(difficulty));
        }
    }

    private void notifyStart(int player, String opponent, String difficulty) {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(() -> current.onStart(player, opponent, difficulty));
        }
    }

    private void notifyScore(int player, int score) {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(() -> current.onScore(player, score));
        }
    }

    private void notifyOpponentDead(int score) {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(() -> current.onOpponentDead(score));
        }
    }

    private void notifyResult(int winner, int myScore, int opponentScore) {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(() -> current.onResult(winner, myScore, opponentScore));
        }
    }

    private void notifyOpponentLeft() {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(current::onOpponentLeft);
        }
    }

    private void notifyError(String message) {
        Listener current = listener;
        if (current != null) {
            mainHandler.post(() -> current.onError(message));
        }
    }

    private void notifyDisconnected() {
        if (disconnectedNotified.compareAndSet(false, true)) {
            Listener current = listener;
            if (current != null) {
                mainHandler.post(current::onDisconnected);
            }
        }
    }
}
