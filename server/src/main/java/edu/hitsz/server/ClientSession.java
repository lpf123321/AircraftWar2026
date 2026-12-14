package edu.hitsz.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 一个已连接的客户端，是服务端的“网络层”。
 *
 * <p>每个客户端对应一个实例和一个读线程：</p>
 * <pre>
 * 读线程：BufferedReader.readLine()
 *         → 一行一个 JSON
 *         → 按 type 分发给 MatchManager
 *
 * 任意线程：send() → synchronized → PrintWriter.println()
 *          → 一行一个 JSON 发给客户端
 * </pre>
 *
 * <p>TCP 是字节流，没有消息边界，因此协议规定必须用换行符分帧。</p>
 */
final class ClientSession implements Runnable {

    private final Socket socket;

    /** 回到 PvpServer，用于断线时从在线集合移除自己。 */
    private final PvpServer server;

    /** 业务处理入口；本类不直接维护房间和分数。 */
    private final MatchManager matchManager;

    /** 保证 close() 只真正执行一次。 */
    private final AtomicBoolean closed = new AtomicBoolean(false);

    /** 同一客户端的写操作必须串行，避免两个线程的 JSON 行交错。 */
    private final Object writeLock = new Object();

    private BufferedReader reader;
    private PrintWriter writer;
    private Thread thread;

    ClientSession(Socket socket, PvpServer server, MatchManager matchManager) {
        this.socket = socket;
        this.server = server;
        this.matchManager = matchManager;
    }

    /**
     * 建立字符流，发送握手消息，然后启动读线程。
     * 注意：start() 本身由 accept 线程调用，不能在这里阻塞读数据。
     */
    void start() {
        try {
            reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new BufferedWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8)), true);
        } catch (IOException e) {
            System.err.println("[server] open streams failed: " + e.getMessage());
            close();
            server.remove(this);
            return;
        }

        // 先告诉客户端协议已就绪；客户端收到后再发 JOIN。
        JsonObject connected = new JsonObject();
        connected.addProperty(Protocol.FIELD_TYPE, Protocol.TYPE_CONNECTED);
        connected.addProperty(Protocol.FIELD_VERSION, Protocol.VERSION);
        connected.addProperty(Protocol.FIELD_MESSAGE, "AircraftWar PvP server ready");
        send(connected);

        thread = new Thread(this, "client-" + socket.getRemoteSocketAddress());
        // 守护线程：JVM 退出时不需要等待所有客户端线程。
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * 读线程主循环：阻塞读一行，解析一条消息。
     * readLine() 返回 null 表示对端正常关闭连接。
     */
    @Override
    public void run() {
        try {
            String line;
            while (!closed.get() && (line = reader.readLine()) != null) {
                String trimmed = line.trim();
                // 某些客户端（例如 Windows PowerShell）第一行可能带 UTF-8 BOM。
                if (trimmed.startsWith("\uFEFF")) {
                    trimmed = trimmed.substring(1);
                }
                if (trimmed.isEmpty()) {
                    continue;
                }
                handleMessage(trimmed);
            }
        } catch (IOException e) {
            if (!closed.get()) {
                System.out.println("[server] read failed for " + getRemoteAddress()
                        + ": " + e.getMessage());
            }
        } finally {
            // 无论正常断开还是异常，都要关闭 Socket 并清理匹配状态。
            close();
            server.remove(this);
        }
    }

    /**
     * 解析一行 JSON，并根据 type 交给对应业务处理。
     * 本类只做协议分发，不修改分数、房间等业务状态。
     */
    private void handleMessage(String line) {
        JsonObject message;
        try {
            message = JsonParser.parseString(line).getAsJsonObject();
        } catch (RuntimeException e) {
            System.err.println("[server] invalid JSON from " + getRemoteAddress()
                    + ": " + line);
            sendError("invalid JSON");
            return;
        }

        String type = readString(message, Protocol.FIELD_TYPE);
        if (type == null || type.isEmpty()) {
            sendError("missing type");
            return;
        }

        System.out.println("[server] recv from " + getRemoteAddress() + ": " + line);

        if (Protocol.TYPE_PING.equals(type)) {
            JsonObject pong = new JsonObject();
            pong.addProperty(Protocol.FIELD_TYPE, Protocol.TYPE_PONG);
            send(pong);
        } else if (Protocol.TYPE_JOIN.equals(type)) {
            matchManager.onJoin(this,
                    readString(message, Protocol.FIELD_NAME),
                    readString(message, Protocol.FIELD_DIFFICULTY));
        } else if (Protocol.TYPE_SCORE.equals(type)) {
            Integer score = readScore(message);
            if (score == null) {
                sendError("invalid score");
                return;
            }
            matchManager.onScore(this, score);
        } else if (Protocol.TYPE_DEAD.equals(type)) {
            Integer score = readScore(message);
            if (score == null) {
                sendError("invalid score");
                return;
            }
            matchManager.onDead(this, score);
        } else if (Protocol.TYPE_LEAVE.equals(type)) {
            matchManager.onLeave(this);
        } else {
            sendError("unsupported type: " + type);
        }
    }

    private static String readString(JsonObject message, String field) {
        if (!message.has(field) || message.get(field).isJsonNull()) {
            return null;
        }
        try {
            return message.get(field).getAsString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Integer readScore(JsonObject message) {
        if (!message.has(Protocol.FIELD_SCORE)
                || message.get(Protocol.FIELD_SCORE).isJsonNull()) {
            return null;
        }
        try {
            return message.get(Protocol.FIELD_SCORE).getAsInt();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * 线程安全地发送一条 JSON 消息。
     * 加锁是必要的：例如房间广播和错误回复可能同时发生。
     */
    void send(JsonObject message) {
        if (closed.get()) {
            return;
        }
        synchronized (writeLock) {
            if (writer != null) {
                writer.println(message.toString());
                if (writer.checkError()) {
                    close();
                }
            }
        }
    }

    private void sendError(String message) {
        JsonObject error = new JsonObject();
        error.addProperty(Protocol.FIELD_TYPE, Protocol.TYPE_ERROR);
        error.addProperty(Protocol.FIELD_MESSAGE, message);
        send(error);
    }

    String getRemoteAddress() {
        return String.valueOf(socket.getRemoteSocketAddress());
    }

    void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("[server] close socket failed: " + e.getMessage());
        }
    }
}
