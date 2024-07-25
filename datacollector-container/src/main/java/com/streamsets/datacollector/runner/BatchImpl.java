package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class BatchImpl implements Batch {
   private final String instanceName;
   private final List records;
   private final String sourceEntity;
   private final String sourceOffset;

   public BatchImpl(String instanceName, String sourceEntity, String sourceOffset, List records) {
      this.instanceName = instanceName;
      this.records = Collections.unmodifiableList(records);
      this.sourceEntity = sourceEntity;
      this.sourceOffset = sourceOffset;
   }

   public String getSourceEntity() {
      return this.sourceEntity;
   }

   public String getSourceOffset() {
      return this.sourceOffset;
   }

   public Iterator getRecords() {
      return this.records.iterator();
   }

   public int getSize() {
      return this.records.size();
   }

   public String toString() {
      return Utils.format("BatchImpl[instance='{}' size='{}']", new Object[]{this.instanceName, this.records.size()});
   }
}
