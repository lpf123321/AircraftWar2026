package edu.hitsz.network;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import edu.hitsz.cloud.CloudRecord;

/**
 * 云排行榜 HTTP 客户端。
 *
 * <p>每个请求都新建一个后台线程：</p>
 * <pre>
 * GET  /api/ranks → JSONArray → List&lt;CloudRecord&gt; → 主线程回调
 * POST /api/ranks → 上传 name/score/difficulty → 主线程回调
 * </pre>
 *
 * <p>使用 HttpURLConnection 是为了不额外引入网络库；回调统一切回主线程。</p>
 */
public final class CloudRankClient {

    private static final String TAG = "CloudRankClient";
    private static final int HTTP_PORT = 8080;
    private static final int TIMEOUT_MS = 8000;

    public interface FetchCallback {
        void onSuccess(List<CloudRecord> records);

        void onFailure(String message);
    }

    public interface UploadCallback {
        void onSuccess();

        void onFailure(String message);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final String baseUrl;

    public CloudRankClient(Context context) {
        String host = NetworkConfig.loadHost(context);
        if (host.startsWith("http://") || host.startsWith("https://")) {
            host = host.substring(host.indexOf("://") + 3);
        }
        this.baseUrl = "http://" + host + ":" + HTTP_PORT;
    }

    /**
     * 查询云榜单。difficulty 为空表示查询全部难度。
     */
    /**
     * 查询云榜单；difficulty 为 null 表示全部难度。
     * 网络请求在后台线程执行，回调在主线程执行。
     */
    public void fetch(String difficulty, FetchCallback callback) {
        new Thread(() -> fetchInternal(difficulty, callback), "cloud-fetch").start();
    }

    private void fetchInternal(String difficulty, FetchCallback callback) {
        HttpURLConnection connection = null;
        try {
            String url = baseUrl + "/api/ranks?limit=20";
            if (difficulty != null && !difficulty.isEmpty()) {
                url += "&difficulty=" + URLEncoder.encode(difficulty, "UTF-8");
            }
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);

            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                postFailure(callback, "HTTP " + code);
                return;
            }

            String body = readAll(connection.getInputStream());
            JSONArray array = new JSONArray(body);
            List<CloudRecord> records = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                records.add(new CloudRecord(
                        item.optString("name", ""),
                        item.optInt("score", 0),
                        item.optString("difficulty", ""),
                        item.optString("time", "")));
            }
            mainHandler.post(() -> callback.onSuccess(records));
        } catch (IOException | JSONException e) {
            Log.w(TAG, "查询云榜单失败", e);
            postFailure(callback, e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * 上传一条成绩。
     */
    /**
     * 上传一条成绩；time 由服务端生成，客户端只发送名字、分数、难度。
     */
    public void upload(String name, int score, String difficulty, UploadCallback callback) {
        new Thread(() -> uploadInternal(name, score, difficulty, callback),
                "cloud-upload").start();
    }

    private void uploadInternal(String name, int score, String difficulty,
                                UploadCallback callback) {
        HttpURLConnection connection = null;
        try {
            JSONObject body = new JSONObject();
            body.put("name", name);
            body.put("score", Math.max(0, score));
            body.put("difficulty", difficulty);

            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            connection = (HttpURLConnection) new URL(baseUrl + "/api/ranks").openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(bytes.length);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");

            try (OutputStream output = connection.getOutputStream()) {
                output.write(bytes);
            }

            int code = connection.getResponseCode();
            if (code == HttpURLConnection.HTTP_OK) {
                mainHandler.post(callback::onSuccess);
            } else {
                postUploadFailure(callback, "HTTP " + code);
            }
        } catch (IOException | JSONException e) {
            Log.w(TAG, "上传云榜单失败", e);
            postUploadFailure(callback, e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readAll(InputStream input) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    private void postFailure(FetchCallback callback, String message) {
        mainHandler.post(() -> callback.onFailure(message == null ? "网络错误" : message));
    }

    private void postUploadFailure(UploadCallback callback, String message) {
        mainHandler.post(() -> callback.onFailure(message == null ? "网络错误" : message));
    }
}
