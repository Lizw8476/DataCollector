package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   GEOIP_00("Database file '{}' does not exist"),
   GEOIP_01("Error reading database file: '{}'"),
   GEOIP_02("Address '{}' from field '{}' not found: '{}'"),
   GEOIP_03("Unknown geolocation occurred: '{}'"),
   GEOIP_04("At least one field is required"),
   GEOIP_05("Supplied database ({}) is not compatible with database type ({})"),
   GEOIP_06("'{}' is not a valid IP address"),
   GEOIP_07("Unknown error occurred during initialization: '{}'"),
   GEOIP_08("Input field name is empty"),
   GEOIP_09("Output field name is empty"),
   GEOIP_10("Database file '{}' must be relative to SDC resources directory in cluster mode"),
   GEOIP_11("Record '{}' does not contain input field '{}'"),
   GEOIP_12("Field type '{}' is only supported for the following database types: {}"),
   GEOIP_13("IP cannot be null");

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
      return new Errors[]{GEOIP_00, GEOIP_01, GEOIP_02, GEOIP_03, GEOIP_04, GEOIP_05, GEOIP_06, GEOIP_07, GEOIP_08, GEOIP_09, GEOIP_10, GEOIP_11, GEOIP_12, GEOIP_13};
   }
}
