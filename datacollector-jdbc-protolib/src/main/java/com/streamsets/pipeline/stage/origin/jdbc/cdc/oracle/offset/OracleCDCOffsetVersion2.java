package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRuleParameter;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.LocalDateTimeDelegate;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.OperationStamp;
import java.time.LocalDateTime;

@OffsetMetadata(
   version = "2",
   handler = OracleCDCOffsetHandlerVersion2.class
)
public class OracleCDCOffsetVersion2 extends Offset {
   @JsonIncluded
   private boolean valid = true;
   @JsonIncluded
   private String mode;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.DELEGATED,
      delegate = LocalDateTimeDelegate.class,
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
   @JsonIncluded
   private OperationStamp oldestPending;

   public OracleCDCOffsetVersion2 fromOffset(OracleCDCOffsetVersion2 offsetEntity) {
      return this.setValid(offsetEntity.isValid()).setMode(offsetEntity.getMode()).setTimestamp(offsetEntity.getTimestamp()).setScn(offsetEntity.getScn()).setTxnId(offsetEntity.getTxnId()).setSequence(offsetEntity.getSequence()).setOldestPending(offsetEntity.getOldestPending());
   }

   public boolean isEmpty() {
      return this.mode == null && this.timestamp == null && this.scn == null && this.txnId == null && this.sequence == 0 && (this.oldestPending == null || !this.oldestPending.isInitialized());
   }

   public OracleCDCOffsetVersion2 invalidate() {
      this.setValid(false);
      return this;
   }

   public boolean isValid() {
      return this.valid;
   }

   public OracleCDCOffsetVersion2 setValid(boolean valid) {
      this.valid = valid;
      return this;
   }

   public String getMode() {
      return this.mode;
   }

   public OracleCDCOffsetVersion2 setMode(String mode) {
      this.mode = mode;
      return this;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public OracleCDCOffsetVersion2 setTimestamp(LocalDateTime timestamp) {
      this.timestamp = timestamp;
      return this;
   }

   public String getScn() {
      return this.scn;
   }

   public OracleCDCOffsetVersion2 setScn(String scn) {
      this.scn = scn;
      return this;
   }

   public String getTxnId() {
      return this.txnId;
   }

   public OracleCDCOffsetVersion2 setTxnId(String txnId) {
      this.txnId = txnId;
      return this;
   }

   public int getSequence() {
      return this.sequence;
   }

   public OracleCDCOffsetVersion2 setSequence(int sequence) {
      this.sequence = sequence;
      return this;
   }

   public OperationStamp getOldestPending() {
      return this.oldestPending;
   }

   public OracleCDCOffsetVersion2 setOldestPending(OperationStamp oldestPending) {
      this.oldestPending = oldestPending;
      return this;
   }

   public String toString() {
      return super.toString() + ',' + "valid" + '=' + '\'' + this.valid + '\'' + ',' + "mode" + '=' + '\'' + this.mode + '\'' + ',' + "timestamp" + '=' + '\'' + this.timestamp + '\'' + ',' + "scn" + '=' + '\'' + this.scn + '\'' + ',' + "txnId" + '=' + '\'' + this.txnId + '\'' + ',' + "sequence" + '=' + '\'' + this.sequence + '\'' + ',' + "oldestPending" + '=' + '\'' + this.oldestPending + '\'' + ',';
   }
}
