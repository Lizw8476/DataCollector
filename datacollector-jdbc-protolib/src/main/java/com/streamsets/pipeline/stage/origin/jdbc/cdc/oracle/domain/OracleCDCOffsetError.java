package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum OracleCDCOffsetError implements ErrorCode {
   ORACLE_CDC_OFFSET_00("Unrecognized Oracle CDC mode: {}"),
   ORACLE_CDC_OFFSET_01("Error deserializing Oracle CDC legacy offset: {} - {}"),
   ORACLE_CDC_OFFSET_02("Error serializing Oracle CDC legacy offset: {} - {}"),
   ORACLE_CDC_OFFSET_03("Modern offsets cannot be deserialized with the legacy algorithm: {} - {}");

   private final String message;

   private OracleCDCOffsetError(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static OracleCDCOffsetError[] $values() {
      return new OracleCDCOffsetError[]{ORACLE_CDC_OFFSET_00, ORACLE_CDC_OFFSET_01, ORACLE_CDC_OFFSET_02, ORACLE_CDC_OFFSET_03};
   }
}
