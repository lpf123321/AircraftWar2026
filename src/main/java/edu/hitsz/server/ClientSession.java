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
 * 一个已连接的客户端。按行读取 JSON 消息，并按行写回 JSON 消息。
 * 所有写操作都加锁，后续对局广播可以从多个线程安全发送。
 */
final class ClientSession implements Runnable {

    private final Socket socket;
    private final PvpServer server;
    private final MatchManager matchManager;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final Object writeLock = new Object();

    private BufferedReader reader;
    private PrintWriter writer;
    private Thread thread;

    ClientSession(Socket socket, PvpServer server, MatchManager matchManager) {
        this.socket = socket;
        this.server = server;
        this.matchManager = matchManager;
    }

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

        JsonObject connected = new JsonObject();
        connected.addProperty(Protocol.FIELD_TYPE, Protocol.TYPE_CONNECTED);
        connected.addProperty(Protocol.FIELD_VERSION, Protocol.VERSION);
        connected.addProperty(Protocol.FIELD_MESSAGE, "AircraftWar PvP server ready");
        send(connected);

        thread = new Thread(this, "client-" + socket.getRemoteSocketAddress());
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void run() {
        try {
            String line;
            while (!closed.get() && (line = reader.readLine()) != null) {
                String trimmed = line.trim();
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
            close();
            server.remove(this);
        }
    }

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
