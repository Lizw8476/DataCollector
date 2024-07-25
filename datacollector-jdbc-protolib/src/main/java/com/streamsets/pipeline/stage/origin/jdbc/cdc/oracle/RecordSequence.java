package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

class RecordSequence implements Serializable {
   private final Map headers;
   private final int seq;
   private final LocalDateTime timestamp;
   private final String sqlString;
   private final int opCode;
   private final RecordIdentifier recordIdentifier;
   protected boolean skip = false;

   RecordSequence(Map headers, String sql, int seq, int opCode, String rsId, String ssn, String rowId, LocalDateTime timestamp) {
      this.recordIdentifier = new RecordIdentifier(rsId, ssn, rowId, opCode, sql);
      this.headers = headers;
      this.sqlString = sql;
      this.seq = seq;
      this.opCode = opCode;
      this.timestamp = timestamp;
   }

   public void skip() {
      this.skip = true;
   }

   public boolean equals(Object o) {
      if (o != null && o instanceof RecordSequence) {
         RecordSequence recordSequence = (RecordSequence)o;
         return this.recordIdentifier.equals(recordSequence.recordIdentifier);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.recordIdentifier.hashCode();
   }

   public RecordIdentifier getRecordIdentifier() {
      return this.recordIdentifier;
   }

   public String getRsId() {
      return this.recordIdentifier.getRsId();
   }

   public Object getSsn() {
      return this.recordIdentifier.getSsn();
   }

   public String getRowId() {
      return this.recordIdentifier.getRowId();
   }

   public Map getHeaders() {
      return this.headers;
   }

   public int getSeq() {
      return this.seq;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public String getSqlString() {
      return this.sqlString;
   }

   public int getOpCode() {
      return this.opCode;
   }

   public String toString() {
      return "RecordSequence {headers=" + StringUtils.join(new Object[]{this.headers, " <> "}) + " - sqlString=" + this.sqlString + " - seq=" + this.seq + " - opCode=" + this.opCode + " - rsId=" + this.recordIdentifier.getRsId() + " - ssn=" + this.recordIdentifier.getSsn() + " - rowId=" + this.recordIdentifier.getRowId() + " - timestamp=" + this.timestamp + " - skip=" + this.skip + " - " + '}';
   }
}
