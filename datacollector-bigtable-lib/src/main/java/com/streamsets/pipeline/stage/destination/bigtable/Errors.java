package com.streamsets.pipeline.stage.destination.bigtable;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   BIGTABLE_01("Error connecting to Cloud Bigtable for project: '{}'  '{}'"),
   BIGTABLE_02("Error creating Cloud Bigtable admin API object: {}"),
   BIGTABLE_03("Time stamp field cannot be blank"),
   BIGTABLE_04("Column family '{}' does not exist and Create Table and Column Families is not enabled"),
   BIGTABLE_05("Cannot access Column Family information: '{}'"),
   BIGTABLE_06("Default ColumnFamily must be specified for qualifier '{}'"),
   BIGTABLE_07("Cannot access credential file '{}' referenced by environment variable '{}'"),
   BIGTABLE_08("Incorrect datatype '{}' for time stamp field '{}'.  Time stamps must be long."),
   BIGTABLE_09("No field names or invalid field name specified for row key '{}'"),
   BIGTABLE_10("Row key field '{}' was not found in record"),
   BIGTABLE_11("Single column row key selected - field path '{}' not found in record."),
   BIGTABLE_12("Cannot convert type: '{}' to '{}'"),
   BIGTABLE_13("Conversion not defined for '{}'"),
   BIGTABLE_14("Time stamp field does not exist: '{}'"),
   BIGTABLE_15("Time stamp conversion failure {}: "),
   BIGTABLE_16("Invalid qualifier (or 'column_family:qualifier') name '{}'"),
   BIGTABLE_17("Failure communicating with Bigtable: '{}'"),
   BIGTABLE_18("Create table '{}' failed: '{}'"),
   BIGTABLE_19("Getting connection to table '{}' failed: '{}'"),
   BIGTABLE_20("Failure inserting into table: '{}'"),
   BIGTABLE_21("Invalid conversion for field '{}' from '{}' to '{}'"),
   BIGTABLE_22("Table '{}' does not exist."),
   BIGTABLE_23("There are no fields in this record to insert into Bigtable "),
   BIGTABLE_24("No field paths are specified to insert into Bigtable");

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
      return new Errors[]{BIGTABLE_01, BIGTABLE_02, BIGTABLE_03, BIGTABLE_04, BIGTABLE_05, BIGTABLE_06, BIGTABLE_07, BIGTABLE_08, BIGTABLE_09, BIGTABLE_10, BIGTABLE_11, BIGTABLE_12, BIGTABLE_13, BIGTABLE_14, BIGTABLE_15, BIGTABLE_16, BIGTABLE_17, BIGTABLE_18, BIGTABLE_19, BIGTABLE_20, BIGTABLE_21, BIGTABLE_22, BIGTABLE_23, BIGTABLE_24};
   }
}
