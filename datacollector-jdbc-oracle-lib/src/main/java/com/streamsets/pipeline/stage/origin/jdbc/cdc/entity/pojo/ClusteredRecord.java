package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageLogMiner;
import java.util.Map;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class ClusteredRecord {
   private final WriterMessageLogMiner message;
   private final RecordDescriptor descriptor;

   public ClusteredRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      this.message = message;
      this.descriptor = descriptor;
   }

   public WriterMessageLogMiner getMessage() {
      return this.message;
   }

   public RecordDescriptor getDescriptor() {
      return this.descriptor;
   }

   public String transaction() {
      return this.getMessage().getData().getLogMinerRecord().getRow().getTransaction();
   }

   public Short operation() {
      return this.getMessage().getData().getLogMinerRecord().getRow().getOperationCode();
   }

   public Map primary() {
      return this.getDescriptor().getPrimaryKey();
   }

   public boolean samePrimaryKey(ClusteredRecord clusteredRecord) {
      return clusteredRecord != null && clusteredRecord.transaction().equals(this.transaction()) && clusteredRecord.getMessage().getData().getLogMinerRecord().getTable().getObject().equals(this.message.getData().getLogMinerRecord().getTable().getObject()) && !this.primary().isEmpty() && !clusteredRecord.primary().isEmpty() && clusteredRecord.primary().equals(this.primary());
   }

   public boolean samePrimaryKeyAndOperation(ClusteredRecord clusteredRecord) {
      return clusteredRecord != null && clusteredRecord.operation().equals(this.operation()) && this.samePrimaryKey(clusteredRecord);
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("message", this.message).append("descriptor", this.descriptor).toString();
   }
}
