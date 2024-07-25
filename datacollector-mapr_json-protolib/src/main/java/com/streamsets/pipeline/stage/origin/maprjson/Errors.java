package com.streamsets.pipeline.stage.origin.maprjson;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   MAPR_JSON_ORIGIN_01("Table name cannot be blank"),
   MAPR_JSON_ORIGIN_03("Failed to create documentStream. key '{}' "),
   MAPR_JSON_ORIGIN_04("Exception calling parse()"),
   MAPR_JSON_ORIGIN_05("Exception creating parserFactory()"),
   MAPR_JSON_ORIGIN_06("Exception getting reference to table '{}'"),
   MAPR_JSON_ORIGIN_07("Exception from Thread.sleep()"),
   MAPR_JSON_ORIGIN_08("Exception trying to restart documentStream. Key value '{}'"),
   MAPR_JSON_ORIGIN_09("Exception Closing table"),
   MAPR_JSON_ORIGIN_10("Exception fetching next document from input."),
   MAPR_JSON_ORIGIN_11("Failed to initialize dataFormatConfig"),
   MAPR_JSON_ORIGIN_12("Failed to fetch a sample document. "),
   MAPR_JSON_ORIGIN_13("Exception parsing binary key.  width '{}' value '{}' ");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{MAPR_JSON_ORIGIN_01, MAPR_JSON_ORIGIN_03, MAPR_JSON_ORIGIN_04, MAPR_JSON_ORIGIN_05, MAPR_JSON_ORIGIN_06, MAPR_JSON_ORIGIN_07, MAPR_JSON_ORIGIN_08, MAPR_JSON_ORIGIN_09, MAPR_JSON_ORIGIN_10, MAPR_JSON_ORIGIN_11, MAPR_JSON_ORIGIN_12, MAPR_JSON_ORIGIN_13};
   }
}
