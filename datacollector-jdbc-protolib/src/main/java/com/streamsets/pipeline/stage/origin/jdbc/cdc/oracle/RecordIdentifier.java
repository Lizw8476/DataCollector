package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import java.io.Serializable;

public class RecordIdentifier implements Serializable {
   private final String rsId;
   private final String ssn;
   private final String rowId;
   private final int sqlHashCode;
   private static final int NEUTRAL_SQL_HASH_CODE = 0;

   public RecordIdentifier(String rsId, String ssn, String rowId, int opCode, String sqlString) {
      this.ssn = ssn;
      this.rsId = rsId;
      this.rowId = rowId;
      this.sqlHashCode = opCode == OracleCDCOperation.LOB_WRITE.getCode() && sqlString != null ? sqlString.hashCode() : 0;
   }

   public boolean equals(Object o) {
      if (o != null && o instanceof RecordIdentifier) {
         RecordIdentifier recordIdentifier = (RecordIdentifier)o;
         if (this.rsId.equals(recordIdentifier.rsId) && this.ssn.equals(recordIdentifier.ssn)) {
            if (this.rowId != null && recordIdentifier.rowId != null) {
               if (this.sqlHashCode != 0) {
                  return this.sqlHashCode == recordIdentifier.sqlHashCode;
               } else {
                  return this.rowId.equals(recordIdentifier.rowId);
               }
            } else {
               return this.sqlHashCode != 0 && this.sqlHashCode == recordIdentifier.sqlHashCode;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.rsId.hashCode() + this.ssn.hashCode() + (this.rowId == null ? 0 : this.rowId.hashCode()) + this.sqlHashCode;
   }

   public String getRsId() {
      return this.rsId;
   }

   public String getSsn() {
      return this.ssn;
   }

   public String getRowId() {
      return this.rowId;
   }

   public int getSqlHashCode() {
      return this.sqlHashCode;
   }
}
