package edu.hitsz.server;

/**
 * AircraftWar 独立服务端入口。
 *
 * <p>一个进程同时提供两个服务：</p>
 * <ul>
 *     <li>TCP 8888：联机对战，负责配对、分数转发和结算；</li>
 *     <li>HTTP 8080：云排行榜，负责成绩上传、查询和清理。</li>
 * </ul>
 *
 * <p>启动流程：创建 PvP 服务端 → 启动云排行榜 HTTP 服务 →
 * 注册关闭钩子 → 进入 PvP 的 accept 循环。</p>
 *
 * <p>用法：{@code java -jar server.jar [pvpPort]}</p>
 */
public final class GameServer {

    private GameServer() {
    }

    public static void main(String[] args) {
        // 默认监听 8888；命令行第一个参数可以覆盖 PvP 端口。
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

        // HTTP 服务启动失败不会影响 PvP；这里只记录错误，让联机仍可用。
        CloudRankHttpServer cloudServer = null;
        try { // 启动云排行榜HTTP服务
            cloudServer = new CloudRankHttpServer(
                    CloudRankHttpServer.DEFAULT_PORT,
                    CloudRankHttpServer.DEFAULT_DATABASE);
            cloudServer.start();
        } catch (Exception e) {
            System.err.println("[cloud] failed to start: " + e.getMessage());
            e.printStackTrace();
        }

        CloudRankHttpServer finalCloudServer = cloudServer;
        // 关闭窗口/Ctrl+C 时释放端口，避免下次启动提示端口被占用。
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
