package edu.hitsz.record;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class RecordDaoImpl implements RecordDao {
    private List<Record> records;
    private final String fileName;

    public RecordDaoImpl(String difficulty) {
        this.records = new ArrayList<>();
        this.fileName = "data_" + difficulty + ".dat";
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
        records.removeIf(record -> record.getTime().equals(time));
        writeToFile();
    }

    @SuppressWarnings("unchecked")
    public void readFromFile() {
        File file = new File(fileName);
        if (!file.exists()) {
            return;
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            records = (List<Record>) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            records = new ArrayList<>();
        }
    }

    public void writeToFile() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName))) {
            out.writeObject(records);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

