package edu.hitsz.record;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 排行榜 SQLite 数据库帮助类。
 * 管理数据库创建、版本升级、连接
 *
 * <p>数据库文件位于应用沙箱：
 * {@code data/data/edu.hitsz/databases/rank.db}。</p>
 */
public class RankDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "rank.db";
    public static final int DB_VERSION = 2;

    public static final String TABLE_NAME = "rank";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_SCORE = "score";
    public static final String COLUMN_TIME = "time";
    public static final String COLUMN_DIFFICULTY = "difficulty";

    public RankDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }
    /** 实际表结构：
     * <p>
   * CREATE TABLE rank (
   *    _id INTEGER PRIMARY KEY, //SQLite 主键，唯一标识一条记录
//   *    name TEXT,               //玩家名
//   *    score INTEGER,           //分数
   *    time TEXT,               //记录时间
   *    difficulty TEXT          //难度
   *); </p>
   */
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_NAME + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY,"
                + COLUMN_NAME + " TEXT,"
                + COLUMN_SCORE + " INTEGER,"
                + COLUMN_TIME + " TEXT,"
                + COLUMN_DIFFICULTY + " TEXT)";
        db.execSQL(sql);
    }
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // 从单表版本升级：补充 difficulty 字段，旧记录默认归入 NORMAL
            db.execSQL("ALTER TABLE " + TABLE_NAME
                    + " ADD COLUMN " + COLUMN_DIFFICULTY + " TEXT");
            db.execSQL("UPDATE " + TABLE_NAME
                    + " SET " + COLUMN_DIFFICULTY + " = 'NORMAL'"
                    + " WHERE " + COLUMN_DIFFICULTY + " IS NULL");
        }
    }
}
