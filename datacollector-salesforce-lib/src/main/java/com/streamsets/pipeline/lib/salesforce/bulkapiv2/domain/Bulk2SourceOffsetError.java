package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Bulk2SourceOffsetError implements ErrorCode {
   BULK2_SOURCE_OFFSET_00("JSON-based offsets cannot be deserialized with legacy algorithms: {} - {}");

   private final String message;

   private Bulk2SourceOffsetError(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Bulk2SourceOffsetError[] $values() {
      return new Bulk2SourceOffsetError[]{BULK2_SOURCE_OFFSET_00};
   }
}
