package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class LogMinerFuzzyRecordSink {
   private final Map records = new TreeMap();

   public void initialize() {
      this.records.clear();
   }

   public void addOperation(LogMinerContent content, FuzzyPolicy policy) {
      switch (policy) {
         case cache:
            this.records.putIfAbsent(content.getChange(), new ArrayList());
            ((List)this.records.get(content.getChange())).add(new LogMinerFuzzyRecord(content));
         case label:
            content.setFuzzy(true);
         default:
      }
   }

   public Iterator iterator() {
      return this.records.entrySet().iterator();
   }

   public static enum FuzzyPolicy {
      cache,
      label;

      // $FF: synthetic method
      private static FuzzyPolicy[] $values() {
         return new FuzzyPolicy[]{cache, label};
      }
   }
}
