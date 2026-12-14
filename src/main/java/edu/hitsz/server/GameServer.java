package edu.hitsz.server;

/**
 * AircraftWar 独立服务端入口。
 *
 * <p>启动联机对战 TCP 服务（默认 8888）和云排行榜 HTTP 服务（默认 8080）。
 * 用法：{@code java -jar server.jar [pvpPort]}</p>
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

        CloudRankHttpServer cloudServer = null;
        try {
            cloudServer = new CloudRankHttpServer(
                    CloudRankHttpServer.DEFAULT_PORT,
                    CloudRankHttpServer.DEFAULT_DATABASE);
            cloudServer.start();
        } catch (Exception e) {
            System.err.println("[cloud] failed to start: " + e.getMessage());
            e.printStackTrace();
        }

        CloudRankHttpServer finalCloudServer = cloudServer;
        // 注册 JVM 关闭钩子
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop();
            if (finalCloudServer != null) {
                finalCloudServer.stop();
            }
        }, "server-shutdown"));

        try {
            server.start(); // 调用 start 进入 accept 循环
        } catch (Exception e) {
            System.err.println("[server] failed to start: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
