package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginLandmark;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class Operation {
   private LogMinerRecord record;
   private OracleCDCOriginOffset offset;

   public void commit(OracleCDCOriginLandmark commitLandmark) {
      this.offset.getCurrentLandmark().setChange(commitLandmark.getChange());
      this.offset.getCurrentLandmark().setTimestamp(commitLandmark.getTimestamp());
      this.offset.getCurrentLandmark().setRecordSetId(commitLandmark.getRecordSetId());
      this.offset.getCurrentLandmark().setSqlSequenceNumber(commitLandmark.getSqlSequenceNumber());
      this.offset.getCurrentLandmark().setRowId(commitLandmark.getRowId());
      this.offset.getCurrentLandmark().setTransaction(commitLandmark.getTransaction());
   }

   public LogMinerRecord getRecord() {
      return this.record;
   }

   public OracleCDCOriginOffset getOffset() {
      return this.offset;
   }

   public void setRecord(OracleCDCOriginRealm realm, LogMinerRecord record, Transaction oldest) {
      this.record = record;
      this.offset = record.getRow().toOffset(realm, oldest);
   }

   public String getQualifier() {
      return this.record.getQualifier();
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("record", this.record).toString();
   }
}
