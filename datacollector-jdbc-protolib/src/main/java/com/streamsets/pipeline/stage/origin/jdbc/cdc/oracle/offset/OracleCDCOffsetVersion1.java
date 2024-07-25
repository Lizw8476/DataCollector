package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRuleParameter;
import com.streamsets.pipeline.api.ext.json.JsonRule.Format;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import java.time.LocalDateTime;

@OffsetMetadata(
   version = "1",
   handler = OracleCDCOffsetHandlerVersion1.class
)
public class OracleCDCOffsetVersion1 extends Offset {
   @JsonIncluded
   private boolean valid = true;
   @JsonIncluded
   private String version;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.BUILTIN,
      format = Format.LOCAL_DATE_TIME,
      parameters = {@JsonRuleParameter(
   key = "zoneId",
   name = "zoneId"
)}
   )
   private LocalDateTime timestamp;
   @JsonIncluded
   private String scn;
   @JsonIncluded
   private String txnId;
   @JsonIncluded
   private int sequence;

   public OracleCDCOffsetVersion1() {
   }

   public OracleCDCOffsetVersion1(String version, LocalDateTime timestamp, String scn, int sequence, String txnId) {
      this.version = version;
      this.scn = scn;
      this.timestamp = timestamp;
      this.sequence = sequence;
      this.txnId = txnId == null ? "" : txnId;
   }

   public boolean isEmpty() {
      return this.version == null && this.timestamp == null && this.scn == null && this.txnId == null && this.sequence == 0;
   }

   public OracleCDCOffsetVersion1 invalidate() {
      this.setValid(false);
      return this;
   }

   public boolean isValid() {
      return this.valid;
   }

   public OracleCDCOffsetVersion1 setValid(boolean valid) {
      this.valid = valid;
      return this;
   }

   public String getVersion() {
      return this.version;
   }

   public OracleCDCOffsetVersion1 setVersion(String version) {
      this.version = version;
      return this;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public OracleCDCOffsetVersion1 setTimestamp(LocalDateTime timestamp) {
      this.timestamp = timestamp;
      return this;
   }

   public String getScn() {
      return this.scn;
   }

   public OracleCDCOffsetVersion1 setScn(String scn) {
      this.scn = scn;
      return this;
   }

   public String getTxnId() {
      return this.txnId;
   }

   public OracleCDCOffsetVersion1 setTxnId(String txnId) {
      this.txnId = txnId;
      return this;
   }

   public int getSequence() {
      return this.sequence;
   }

   public OracleCDCOffsetVersion1 setSequence(int sequence) {
      this.sequence = sequence;
      return this;
   }

   public String toString() {
      return super.toString() + ',' + "valid" + '=' + '\'' + this.valid + '\'' + ',' + "version" + '=' + '\'' + this.version + '\'' + ',' + "timestamp" + '=' + '\'' + this.timestamp + '\'' + ',' + "scn" + '=' + '\'' + this.scn + '\'' + ',' + "txnId" + '=' + '\'' + this.txnId + '\'' + ',' + "sequence" + '=' + '\'' + this.sequence + '\'' + ',';
   }
}
