package edu.hitsz.server;

/**
 * AircraftWar 独立服务端入口。
 *
 * <p>第一步：在 8888 端口启动 TCP 服务，接受客户端连接。
 * 用法：{@code java -jar server.jar [port]}</p>
 */
public final class GameServer {

    private GameServer() {
    }

    public static void main(String[] args) {
        int port = PvpServer.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port: " + args[0]);
                System.exit(2);
            }
        }

        PvpServer server = new PvpServer(port);
        // 注册 JVM 关闭钩子
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "server-shutdown"));

        try {
            server.start(); // 调用start进入accept循环
        } catch (Exception e) {
            System.err.println("[server] failed to start: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
