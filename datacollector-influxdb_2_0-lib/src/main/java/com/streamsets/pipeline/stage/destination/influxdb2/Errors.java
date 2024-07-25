package com.streamsets.pipeline.stage.destination.influxdb2;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   INFLUX_01("Bucket '{}' not found."),
   INFLUX_02("Organization '{}' not found."),
   INFLUX_03("Retention time should be either 0 (infinite) or bigger than 1h. Current value: {} seconds"),
   INFLUX_04("Record is missing the specified field '{}'"),
   INFLUX_05("The specified tag field '{}' is a List. It must be either a Map or a value representable by a string."),
   INFLUX_06("The field '{}' contains a '{}' which cannot be used for the time value."),
   INFLUX_07("Unable to authenticate using the provided token."),
   INFLUX_08("Failed to create InfluxDB client."),
   INFLUX_09("Failed to reach the InfluxDB server");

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
      return new Errors[]{INFLUX_01, INFLUX_02, INFLUX_03, INFLUX_04, INFLUX_05, INFLUX_06, INFLUX_07, INFLUX_08, INFLUX_09};
   }
}
