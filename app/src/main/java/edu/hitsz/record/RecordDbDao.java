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
 * 通过 difficulty 字段隔离不同难度的排行榜。</p>
 */
public class RecordDbDao implements RecordDao {

    private final RankDbHelper dbHelper;
    private final String difficulty;

    public RecordDbDao(Context context) {
        this(context, "NORMAL");
    }

    /**创建{@link RankDbHelper}; 保存当前排行榜的难度*/
    public RecordDbDao(Context context, String difficulty) {
        this.dbHelper = new RankDbHelper(context);
        this.difficulty = (difficulty == null || difficulty.isEmpty())
                ? "NORMAL" : difficulty;
    }

    /**实现数据库查询功能*/
    @Override
    public List<Record> getAllRecords() {
        List<Record> records = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] columns = {
                RankDbHelper.COLUMN_ID,
                RankDbHelper.COLUMN_NAME,
                RankDbHelper.COLUMN_SCORE,
                RankDbHelper.COLUMN_TIME
        };
        String selection = RankDbHelper.COLUMN_DIFFICULTY + " = ?";
        String[] selectionArgs = {difficulty};

        try (Cursor cursor = db.query(
                RankDbHelper.TABLE_NAME,
                columns,
                selection,
                selectionArgs,
                null,
                null,
                RankDbHelper.COLUMN_SCORE + " DESC")) {

            int idIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_ID);
            int nameIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_NAME);
            int scoreIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_SCORE);
            int timeIndex = cursor.getColumnIndexOrThrow(RankDbHelper.COLUMN_TIME);

            while (cursor.moveToNext()) {
                records.add(new Record(
                        cursor.getLong(idIndex),
                        cursor.getString(nameIndex),
                        cursor.getInt(scoreIndex),
                        cursor.getString(timeIndex)));
            }
        }
        return records;
    }

    /**实现新增数据库中的记录功能*/
    @Override
    public void doAdd(Record record) {
        ContentValues values = new ContentValues();
        values.put(RankDbHelper.COLUMN_NAME, record.getUserName());
        values.put(RankDbHelper.COLUMN_SCORE, record.getScore());
        values.put(RankDbHelper.COLUMN_TIME, record.getTime());
        values.put(RankDbHelper.COLUMN_DIFFICULTY, difficulty);
        dbHelper.getWritableDatabase()
                .insert(RankDbHelper.TABLE_NAME, null, values);
    }

    /**实现删除数据库中的记录功能*/
    @Override
    public void doDelete(Record record) {
        if (record == null) {
            return;
        }

        // 用数据库主键 _id 精确删除单条记录。
        // 不能只按 time 删除：同一分钟内的多条记录时间完全相同，
        // 按 time 会把它们全部删掉。
        String selection;
        String[] selectionArgs;
        if (record.getId() > 0) {
            selection = RankDbHelper.COLUMN_ID + " = ? AND "
                    + RankDbHelper.COLUMN_DIFFICULTY + " = ?";
            selectionArgs = new String[]{
                    String.valueOf(record.getId()), difficulty};
        } else {
            selection = RankDbHelper.COLUMN_TIME + " = ? AND "
                    + RankDbHelper.COLUMN_DIFFICULTY + " = ?";
            selectionArgs = new String[]{record.getTime(), difficulty};
        }
        dbHelper.getWritableDatabase().delete(
                RankDbHelper.TABLE_NAME, selection, selectionArgs);
    }

    /**
     * 页面销毁时调用，释放数据库资源。
     */
    public void close() {
        dbHelper.close();
    }
}
