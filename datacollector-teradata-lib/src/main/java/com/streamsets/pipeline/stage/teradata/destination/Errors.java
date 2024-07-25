package com.streamsets.pipeline.stage.teradata.destination;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   TERADATA_01("Could not create SQL DataSource: {}"),
   TERADATA_02("Could not load table definition: {}"),
   TERADATA_03("Could not create SQL FastLoad DataSource: {}"),
   TERADATA_04("Local Staging File Location using FastLoad only supports CSV Staging Format"),
   TERADATA_05("CDC data is only supported for Standalone pipeline execution mode"),
   TERADATA_06("CDC data is only supported for single-threaded pipelines"),
   TERADATA_07("Parquet Staging File Format does not support GZIP compression"),
   TERADATA_08("Local Staging Location does not support GZIP compression"),
   TERADATA_09("Could not obtain any valid '{}'"),
   TERADATA_10("Each list of key columns must be associated with a table"),
   TERADATA_11("Invalid table name: '{}'"),
   TERADATA_12("Could not perform SQL operation: {}"),
   TERADATA_13("Table '{}' column '{}' unsupported type '{}'"),
   TERADATA_14("Record associated to table '{}' is not valid"),
   TERADATA_15("Table Auto Create is not set and table '{}' does not exist"),
   TERADATA_16("Error trying to evaluate table name: '{}'"),
   TERADATA_17("Error trying to get table from table definition store: '{}'"),
   TERADATA_18("Table Auto Create can only be set when Data Drift is enabled"),
   TERADATA_19("Unexpected Stage Location '{}'"),
   TERADATA_22("Field '{}' type '{}' cannot be converted to a Teradata column type"),
   TERADATA_32("Could not create FastLoad Job for table {}: {}"),
   TERADATA_34("Teradata load request failed: '{}'"),
   TERADATA_35("Could not cleanup the staged file: {}"),
   TERADATA_36("Could not get a Stage File Accessor instance to write the records: '{}'"),
   TERADATA_37("Runnable process batch failed: {}"),
   TERADATA_100("Teradata Driver not found");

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
      return new Errors[]{TERADATA_01, TERADATA_02, TERADATA_03, TERADATA_04, TERADATA_05, TERADATA_06, TERADATA_07, TERADATA_08, TERADATA_09, TERADATA_10, TERADATA_11, TERADATA_12, TERADATA_13, TERADATA_14, TERADATA_15, TERADATA_16, TERADATA_17, TERADATA_18, TERADATA_19, TERADATA_22, TERADATA_32, TERADATA_34, TERADATA_35, TERADATA_36, TERADATA_37, TERADATA_100};
   }
}
