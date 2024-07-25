package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.Record;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ProcessedSink {
   private Map processedRecords = new LinkedHashMap();

   public void addRecord(String stage, Record record) {
      List records = (List)this.processedRecords.computeIfAbsent(stage, (k) -> {
         return new LinkedList();
      });
      records.add(record);
   }

   public void addRecords(String stage, Collection records) {
      Collection r = (Collection)this.processedRecords.computeIfAbsent(stage, (k) -> {
         return new LinkedList();
      });
      r.addAll(records);
   }

   public Optional getProcessedRecords(String stage) {
      return Optional.ofNullable((List)this.processedRecords.get(stage));
   }

   public void clear() {
      this.processedRecords.clear();
   }
}
