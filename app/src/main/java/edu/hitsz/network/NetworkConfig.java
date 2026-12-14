package edu.hitsz.network;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 联机对战服务器配置。
 *
 * <p>模拟器访问宿主机默认使用 10.0.2.2；真机需要填写 PC 的局域网 IP。</p>
 */
public final class NetworkConfig {

    private static final String PREFS_NAME = "pvp_settings";
    private static final String KEY_HOST = "server_host";
    private static final String KEY_PORT = "server_port";
    private static final String KEY_NAME = "player_name";
    private static final String KEY_DIFFICULTY = "pvp_difficulty";

    public static final String DEFAULT_HOST = "10.0.2.2";
    public static final int DEFAULT_PORT = 8888;
    public static final String DEFAULT_NAME = "玩家";
    public static final String DEFAULT_DIFFICULTY = "NORMAL";

    private NetworkConfig() {
    }

    public static String loadHost(Context context) {
        return preferences(context).getString(KEY_HOST, DEFAULT_HOST);
    }

    public static int loadPort(Context context) {
        return preferences(context).getInt(KEY_PORT, DEFAULT_PORT);
    }

    public static String loadName(Context context) {
        return preferences(context).getString(KEY_NAME, DEFAULT_NAME);
    }

    public static String loadDifficulty(Context context) {
        return preferences(context).getString(KEY_DIFFICULTY, DEFAULT_DIFFICULTY);
    }

    public static void save(Context context, String host, int port,
                            String name, String difficulty) {
        preferences(context).edit()
                .putString(KEY_HOST, host)
                .putInt(KEY_PORT, port)
                .putString(KEY_NAME, name)
                .putString(KEY_DIFFICULTY, difficulty)
                .apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
