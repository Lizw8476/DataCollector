package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageLogMiner;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public abstract class BatchContextWrapper {
   protected final OracleCDCOriginRealm realm;
   private final BatchContext batchContext;
   protected final Set identifierSet = new HashSet();

   public BatchContextWrapper(OracleCDCOriginRealm realm) {
      this.realm = realm;
      this.batchContext = realm.getContext().startBatch();
   }

   public BatchContext stop() {
      this.identifierSet.clear();
      return this.batchContext;
   }

   public abstract boolean addRecord(WriterMessageLogMiner var1, RecordDescriptor var2);

   public void addRecord(Record record, String... lanes) {
      this.batchContext.getBatchMaker().addRecord(record, lanes);
      Object recordValue = record.get();
      if ((recordValue == null || recordValue instanceof List && ((List)recordValue).isEmpty() || recordValue instanceof Map && ((Map)recordValue).isEmpty()) && LogVault.isWarnEnabled()) {
         LogVault.warn((String)"Generating a record with no value: {}", (Object)this.recordToString(record));
      }

   }

   public void toEvent(EventRecord event) {
      this.batchContext.toEvent(event);
   }

   public void toError(Record record, ErrorCode error, Object... arguments) {
      this.batchContext.toError(record, error, arguments);
   }

   private String recordToString(Record record) {
      Map headers = new HashMap();
      record.getHeader().getAttributeNames().forEach((name) -> {
         headers.put(name, record.getHeader().getAttribute(name));
      });
      return (new ToStringBuilder(record, ToStringStyle.JSON_STYLE)).append("Record Header", StringUtils.join(new Map[]{headers})).append("Record Value", record.get().toString()).toString();
   }
}
