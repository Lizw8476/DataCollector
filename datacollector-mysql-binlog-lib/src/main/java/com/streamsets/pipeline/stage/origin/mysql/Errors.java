package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   MYSQL_001("Error fetching data from MySql: {}"),
   MYSQL_002("Table {}.{} metadata not found"),
   MYSQL_003("Error connecting to MySql: {}"),
   MYSQL_004("Error processing MySql event {} at offset {}: {}"),
   MYSQL_006("MySql unexpected server error"),
   MYSQL_007("Ignore tables format error: {}"),
   MYSQL_008("Include tables format error: {}"),
   MYSQL_009("Couldn't parse JSON column value: {}"),
   MYSQL_010("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   MYSQL_011("Connection string should be a valid URL {}, e.g. jdbc:mysql://<host>:<port>(/path)(?param1=value1&param2=value2...)"),
   MYSQL_012("Failing pipeline after exceeding the allowed frequency of error events: {} - {}. The stage should self-recover after restart"),
   MYSQL_013("Unable to destroy a disconnected connection"),
   MYSQL_014("Unable to reset connection"),
   MYSQL_015("Unknown event type raised: {}"),
   MYSQL_016("Failing pipeline after exceeding the allowed frequency of connection error events: {} - {}. The stage should self-recover after restart"),
   MYSQL_017("Failing pipeline after exceeding the allowed frequency of connection events: {} - {}. The stage should self-recover after restart"),
   MYSQL_018("Composed offset is null"),
   MYSQL_019("Composed offset is empty"),
   MYSQL_020("Composed offset contains more than two offsets"),
   MYSQL_021("Data offset is null, what means no last offset yet "),
   MYSQL_022("Composed offset has only one offset. Metadata offset will be assumed the same as data offset. - {}"),
   MYSQL_023("Unable to reconnect a reusable metadata connection"),
   MYSQL_024("Position offset contains more than two fragments: <{}>"),
   MYSQL_025("Position offset is null: <{}>"),
   MYSQL_026("Position offset contains less than two fragments: <{}>"),
   MYSQL_027("Position offset second fragment is not a number and a valid number: <{}>"),
   MYSQL_028("Unable to encode string: <{}>"),
   MYSQL_029("Unable to decode string: <{}>");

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
      return new Errors[]{MYSQL_001, MYSQL_002, MYSQL_003, MYSQL_004, MYSQL_006, MYSQL_007, MYSQL_008, MYSQL_009, MYSQL_010, MYSQL_011, MYSQL_012, MYSQL_013, MYSQL_014, MYSQL_015, MYSQL_016, MYSQL_017, MYSQL_018, MYSQL_019, MYSQL_020, MYSQL_021, MYSQL_022, MYSQL_023, MYSQL_024, MYSQL_025, MYSQL_026, MYSQL_027, MYSQL_028, MYSQL_029};
   }
}
