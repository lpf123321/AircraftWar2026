package edu.hitsz.server;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 云排行榜 HTTP 服务，默认监听 8080。
 *
 * <p>接口一览：</p>
 * <ul>
 *     <li>POST /api/ranks：上传一条成绩；</li>
 *     <li>GET /api/ranks?difficulty=HARD&amp;limit=20：查询榜单；</li>
 *     <li>DELETE /api/ranks：清空全部；</li>
 *     <li>DELETE /api/ranks?difficulty=HARD：按难度清空；</li>
 *     <li>DELETE /api/ranks/{id}：按主键删除一条。</li>
 * </ul>
 *
 * <p>HTTP 请求由固定大小线程池处理，数据库操作在请求线程中完成。
 * 每个请求都使用独立的 JDBC 连接，避免共享连接带来的线程安全问题。</p>
 */
public final class CloudRankHttpServer {

    public static final int DEFAULT_PORT = 8080;
    public static final String DEFAULT_DATABASE = "cloud_rank.db";

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final HttpServer server;
    private final CloudRankDao dao;
    private final Gson gson = new Gson();
    /** HTTP 请求并发处理线程；避免一个慢请求阻塞其他请求。 */
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public CloudRankHttpServer(int port, String databaseFile)
            throws IOException, SQLException {
        this.dao = new CloudRankDao(databaseFile);
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/api/ranks", new RankHandler());
        this.server.setExecutor(executor);
    }

    public void start() {
        server.start();
        System.out.println("[cloud] HTTP leaderboard listening on 0.0.0.0:"
                + server.getAddress().getPort());
    }

    public void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    private final class RankHandler implements HttpHandler {

        /**
         * 根据 HTTP 方法分流：POST 入库、GET 查询、DELETE 清理。
         * 所有异常统一转成 JSON 错误响应，避免客户端收到 HTML 错误页。
         */
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                String method = exchange.getRequestMethod();
                if ("POST".equalsIgnoreCase(method)) {
                    handlePost(exchange);
                } else if ("GET".equalsIgnoreCase(method)) {
                    handleGet(exchange);
                } else if ("DELETE".equalsIgnoreCase(method)) {
                    handleDelete(exchange);
                } else {
                    replyError(exchange, 405, "method not allowed");
                }
            } catch (Exception e) {
                System.err.println("[cloud] request failed: " + e.getMessage());
                replyError(exchange, 500, "internal server error");
            } finally {
                exchange.close();
            }
        }

        /**
         * 处理成绩上传。
         * 客户端只提供 name/score/difficulty，time 一律由服务端生成，
         * 避免客户端伪造时间或不同设备时间不一致。
         */
        private void handlePost(HttpExchange exchange) throws IOException {
            String body;
            try (InputStream input = exchange.getRequestBody()) {
                body = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }

            CloudRank request;
            try {
                request = gson.fromJson(body, CloudRank.class);
            } catch (JsonSyntaxException e) {
                replyError(exchange, 400, "invalid JSON");
                return;
            }

            String name = request == null ? null : request.getName();
            if (name == null || name.trim().isEmpty()) {
                replyError(exchange, 400, "name is required");
                return;
            }
            name = name.trim();
            if (name.length() > 12) {
                name = name.substring(0, 12);
            }

            int score = request.getScore();
            if (score < 0) {
                replyError(exchange, 400, "score must be non-negative");
                return;
            }

            String difficulty = request.getDifficulty();
            if (!isValidDifficulty(difficulty)) {
                replyError(exchange, 400, "difficulty must be EASY/NORMAL/HARD");
                return;
            }

            CloudRank rank = new CloudRank(
                    name, score, difficulty, LocalDateTime.now().format(TIME_FORMAT));
            try {
                dao.insert(rank);
            } catch (SQLException e) {
                System.err.println("[cloud] insert failed: " + e.getMessage());
                replyError(exchange, 500, "database error");
                return;
            }

            replyJson(exchange, 200, "{\"code\":0}");
        }

        /**
         * 查询云榜单。
         * 难度和条数都在服务端校验并限制，排序由 SQL 的 ORDER BY score DESC 完成。
         */
        private void handleGet(HttpExchange exchange) throws IOException {
            Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
            String difficulty = query.get("difficulty");
            if (difficulty != null && !difficulty.isEmpty()) {
                difficulty = difficulty.toUpperCase();
                if (!isValidDifficulty(difficulty)) {
                    replyError(exchange, 400, "invalid difficulty");
                    return;
                }
            }

            int limit = 20;
            String limitText = query.get("limit");
            if (limitText != null) {
                try {
                    limit = Integer.parseInt(limitText);
                } catch (NumberFormatException e) {
                    replyError(exchange, 400, "invalid limit");
                    return;
                }
            }
            limit = Math.max(1, Math.min(limit, 100));

            try {
                List<CloudRank> ranks = dao.query(difficulty, limit);
                replyJson(exchange, 200, gson.toJson(ranks));
            } catch (SQLException e) {
                System.err.println("[cloud] query failed: " + e.getMessage());
                replyError(exchange, 500, "database error");
            }
        }

        /**
         * 管理接口：
         * <ul>
         *     <li>/api/ranks：按可选 difficulty 清空；</li>
         *     <li>/api/ranks/{id}：按主键删除单条。</li>
         * </ul>
         */
        private void handleDelete(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String prefix = "/api/ranks";
            String suffix = path.length() > prefix.length()
                    ? path.substring(prefix.length()) : "";

            try {
                if (suffix.isEmpty() || "/".equals(suffix)) {
                    Map<String, String> query =
                            parseQuery(exchange.getRequestURI().getRawQuery());
                    String difficulty = query.get("difficulty");
                    if (difficulty != null && !difficulty.isEmpty()) {
                        difficulty = difficulty.toUpperCase();
                        if (!isValidDifficulty(difficulty)) {
                            replyError(exchange, 400, "invalid difficulty");
                            return;
                        }
                    }
                    int deleted = dao.clear(difficulty);
                    replyJson(exchange, 200,
                            "{\"code\":0,\"deleted\":" + deleted + "}");
                    return;
                }

                if (!suffix.startsWith("/")) {
                    replyError(exchange, 404, "not found");
                    return;
                }

                long id = Long.parseLong(suffix.substring(1));
                int deleted = dao.deleteById(id);
                replyJson(exchange, 200,
                        "{\"code\":0,\"deleted\":" + deleted + "}");
            } catch (NumberFormatException e) {
                replyError(exchange, 400, "invalid id");
            } catch (SQLException e) {
                System.err.println("[cloud] delete failed: " + e.getMessage());
                replyError(exchange, 500, "database error");
            }
        }
    }

    private static boolean isValidDifficulty(String difficulty) {
        return "EASY".equals(difficulty)
                || "NORMAL".equals(difficulty)
                || "HARD".equals(difficulty);
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> result = new HashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return result;
        }
        for (String part : rawQuery.split("&")) {
            int index = part.indexOf('=');
            if (index <= 0) {
                continue;
            }
            String key = URLDecoder.decode(part.substring(0, index), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(part.substring(index + 1), StandardCharsets.UTF_8);
            result.put(key, value);
        }
        return result;
    }

    private void replyJson(HttpExchange exchange, int status, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private void replyError(HttpExchange exchange, int status, String message)
            throws IOException {
        String body = "{\"code\":" + status + ",\"message\":\""
                + message.replace("\"", "\\\"") + "\"}";
        replyJson(exchange, status, body);
    }
}
