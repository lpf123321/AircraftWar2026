package edu.hitsz.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * AircraftWar 联机对战 TCP 服务端。
 *
 * <p>负责接受客户端连接，并把配对和消息处理交给 {@link MatchManager}。</p>
 */
public final class PvpServer {

    public static final int DEFAULT_PORT = 8888;

    private final int port;

    /**
     * 当前在线连接。accept 线程添加，客户端读线程移除，stop 线程遍历关闭，
     * 因此必须使用并发集合。
     */
    private final Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();

    /** 配对和房间状态的业务入口，所有客户端共享同一个实例。 */
    private final MatchManager matchManager = new MatchManager();

    /** 防止 start/stop 重复执行。 */
    private final AtomicBoolean running = new AtomicBoolean(false);

    /** volatile 保证 stop() 关闭 serverSocket 时 accept 线程能看到最新引用。 */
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
        // 允许服务端重启时复用同一个端口，减少 TIME_WAIT 影响。
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(port));
        serverSocket = socket;

        System.out.println("[server] AircraftWar PvP server listening on 0.0.0.0:" + port);
        try {
            while (running.get()) {
                // accept 会阻塞等待新连接；每个连接交给自己的线程读取。
                Socket client = socket.accept();
                // 联机报文很小，关闭 Nagle 可以降低小包延迟。
                client.setTcpNoDelay(true);
                ClientSession session = new ClientSession(client, this, matchManager);
                sessions.add(session);
                session.start();
                System.out.println("[server] client connected: " + client.getRemoteSocketAddress()
                        + " (online=" + sessions.size() + ")");
            }
        } catch (IOException e) {
            // stop() 会主动关闭 ServerSocket，此时 accept 抛异常属于正常退出。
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
