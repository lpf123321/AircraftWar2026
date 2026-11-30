package edu.hitsz.record;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 排行榜文件存储 DAO。
 *
 * <p>复用 Windows 版 DAO 的读写逻辑，文件路径改为 Android 应用沙箱：
 * {@code context.getFilesDir()/records.dat}。</p>
 */
public class RecordDaoImpl implements RecordDao {

    private static final String TAG = "RecordDaoImpl";

    private List<Record> records;
    private final File dataFile;

    public RecordDaoImpl(Context context) {
        this(context, "NORMAL");
    }

    public RecordDaoImpl(Context context, String difficulty) {
        Context appContext = context.getApplicationContext();
        String safeDifficulty =
                (difficulty == null || difficulty.isEmpty()) ? "NORMAL" : difficulty;
        this.dataFile = new File(appContext.getFilesDir(),
                "data_" + safeDifficulty + ".dat");
        this.records = new ArrayList<>();
        readFromFile();
    }

    @Override
    public List<Record> getAllRecords() {
        records.sort((r1, r2) -> Integer.compare(r2.getScore(), r1.getScore()));
        return records;
    }

    @Override
    public void doAdd(Record record) {
        records.add(record);
        writeToFile();
    }

    @Override
    public void doDelete(String time) {
        records.removeIf(record -> Objects.equals(record.getTime(), time));
        writeToFile();
    }

    @SuppressWarnings("unchecked")
    public void readFromFile() {
        if (!dataFile.exists()) {
            return;
        }
        try (ObjectInputStream in =
                     new ObjectInputStream(new FileInputStream(dataFile))) {
            Object data = in.readObject();
            if (data instanceof List) {
                records = (List<Record>) data;
            } else {
                records = new ArrayList<>();
            }
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            Log.e(TAG, "读取排行榜文件失败", e);
            records = new ArrayList<>();
        }
    }

    public void writeToFile() {
        try (ObjectOutputStream out =
                     new ObjectOutputStream(new FileOutputStream(dataFile))) {
            out.writeObject(records);
        } catch (IOException e) {
            Log.e(TAG, "写入排行榜文件失败", e);
        }
    }
}
