package edu.hitsz.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * AircraftWar 联机对战 TCP 服务端骨架。
 *
 * <p>第一步只接受连接并支持 PING/PONG 握手；
 * 配对、分数转发和结算在第二步实现。</p>
 */
public final class PvpServer {

    public static final int DEFAULT_PORT = 8888;

    private final int port;
    private final Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();
    private final MatchManager matchManager = new MatchManager();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile ServerSocket serverSocket;

    public PvpServer(int port) {
        this.port = port;
    }

    /**
     * 启动 accept 循环。该方法会阻塞，直到调用 {@link #stop()}。
     */
    public void start() throws IOException {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("server already running");
        }

        ServerSocket socket = new ServerSocket();
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(port));
        serverSocket = socket;

        System.out.println("[server] AircraftWar PvP server listening on 0.0.0.0:" + port);
        try {
            while (running.get()) {
                Socket client = socket.accept();
                client.setTcpNoDelay(true);
                ClientSession session = new ClientSession(client, this, matchManager);
                sessions.add(session);
                session.start();
                System.out.println("[server] client connected: " + client.getRemoteSocketAddress()
                        + " (online=" + sessions.size() + ")");
            }
        } catch (IOException e) {
            if (running.get()) {
                throw e;
            }
            System.out.println("[server] accept loop stopped");
        } finally {
            closeServerSocket();
            running.set(false);
        }
    }

    void remove(ClientSession session) {
        matchManager.onDisconnect(session);
        if (sessions.remove(session)) {
            System.out.println("[server] client disconnected: "
                    + session.getRemoteAddress() + " (online=" + sessions.size() + ")");
        }
    }

    /**
     * 停止接收新连接，并关闭所有客户端会话。
     */
    public void stop() {
        running.set(false);
        closeServerSocket();
        matchManager.shutdown();
        for (ClientSession session : sessions) {
            session.close();
        }
        sessions.clear();
        System.out.println("[server] stopped");
    }

    public int getPort() {
        return port;
    }

    public int getOnlineCount() {
        return sessions.size();
    }

    private void closeServerSocket() {
        ServerSocket socket = serverSocket;
        serverSocket = null;
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("[server] close ServerSocket failed: " + e.getMessage());
            }
        }
    }
}
