package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   INFLUX_01("Database '{}' not found."),
   INFLUX_02("Record root is expected to be a Map, but was a '{}'"),
   INFLUX_03("Record is missing collectd plugin field."),
   INFLUX_04("Record is missing either a 'time' or 'time_hires' field."),
   INFLUX_05("Unrecognized Record Converter type: '{}'"),
   INFLUX_06("Record doesn't contain any values."),
   INFLUX_07("Record is missing the specified field '{}'"),
   INFLUX_08("The specified tag field '{}' is a List. It must be either a Map or a value representable by a string."),
   INFLUX_09("The field '{}' contains a '{}' which cannot be used for the time value."),
   INFLUX_10("Failed to reach the InfluxDB server"),
   INFLUX_11("Authentication failed");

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
      return new Errors[]{INFLUX_01, INFLUX_02, INFLUX_03, INFLUX_04, INFLUX_05, INFLUX_06, INFLUX_07, INFLUX_08, INFLUX_09, INFLUX_10, INFLUX_11};
   }
}
