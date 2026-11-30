package edu.hitsz.record;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * 排行榜 SQLite 存储 DAO。
 *
 * <p>与 {@link RecordDaoImpl} 实现同一个 {@link RecordDao} 接口，
 * Activity 和 Adapter 不需要因为存储方式改变而修改。</p>
 */
public class RecordDbDao implements RecordDao {

    private final RankDbHelper dbHelper;

    public RecordDbDao(Context context) {
        this.dbHelper = new RankDbHelper(context);
    }

    @Override
    public List<Record> getAllRecords() {
        List<Record> records = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RankDbHelper.COLUMN_NAME,
                RankDbHelper.COLUMN_SCORE,
                RankDbHelper.COLUMN_TIME
        };
        try (Cursor cursor = db.query(
                RankDbHelper.TABLE_NAME,
                columns,
                null,
                null,
                null,
                null,
                RankDbHelper.COLUMN_SCORE + " DESC")) {

            int nameIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_NAME);
            int scoreIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_SCORE);
            int timeIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_TIME);

            while (cursor.moveToNext()) {
                records.add(new Record(
                        cursor.getString(nameIndex),
                        cursor.getInt(scoreIndex),
                        cursor.getString(timeIndex)));
            }
        }
        return records;
    }

    @Override
    public void doAdd(Record record) {
        ContentValues values = new ContentValues();
        values.put(RankDbHelper.COLUMN_NAME, record.getUserName());
        values.put(RankDbHelper.COLUMN_SCORE, record.getScore());
        values.put(RankDbHelper.COLUMN_TIME, record.getTime());
        dbHelper.getWritableDatabase()
                .insert(RankDbHelper.TABLE_NAME, null, values);
    }

    @Override
    public void doDelete(String time) {
        dbHelper.getWritableDatabase().delete(
                RankDbHelper.TABLE_NAME,
                RankDbHelper.COLUMN_TIME + " = ?",
                new String[]{time});
    }

    /**
     * 页面销毁时可调用，释放数据库资源。
     */
    public void close() {
        dbHelper.close();
    }
}
