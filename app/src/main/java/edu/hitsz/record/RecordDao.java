package edu.hitsz.record;

import java.util.List;

public interface RecordDao {
    List<Record> getAllRecords();
    void doAdd(Record record);
    void doDelete(Record record);
}
