package com.streamsets.stage.config;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum DataLoadingErrors implements ErrorCode {
   DATA_LOADING_00("Could not create SQL DataSource: {}"),
   DATA_LOADING_01("Could not serialize row: {}"),
   DATA_LOADING_02("Upload interrupted: {}"),
   DATA_LOADING_03("Upload failed '{}', {}"),
   DATA_LOADING_04("Stage does not define an '{}' URL '{}'"),
   DATA_LOADING_05("Stage defines an invalid URL '{}'"),
   DATA_LOADING_06("Could not access the S3 bucket associated with the stage: {}"),
   DATA_LOADING_07("Could not create S3 client: {}"),
   DATA_LOADING_08("Stage File Name Prefix cannot start with '/'"),
   DATA_LOADING_09("Could not obtain any valid '{}'"),
   DATA_LOADING_10("Could not access the Azure container associated with the stage: {}"),
   DATA_LOADING_11("Record does not have row fieldPath '{}'"),
   DATA_LOADING_12("Record does not have CDC operation"),
   DATA_LOADING_13("Field '{}' must be a MAP or LIST_MAP"),
   DATA_LOADING_14("Failed to compress file: {}"),
   DATA_LOADING_15("Failed to parse Avro schema: {}"),
   DATA_LOADING_16("Failed to create Avro file: {}"),
   DATA_LOADING_17("Failed get Credentials Provider: {}"),
   DATA_LOADING_18("Missing field '{}'"),
   DATA_LOADING_19("Field '{}' has invalid type '{}', column type is '{}'"),
   DATA_LOADING_20("Error when getting Table Definition from cache for table '{}': {}"),
   DATA_LOADING_22("Record has incorrect JDBC primary key header {}."),
   DATA_LOADING_23("Record is missing the '{}' key field"),
   DATA_LOADING_24("Incorrect next CDC operation INSERT/UNDELETE for current CDC operation INSERT/UPSERT/UNDELETE"),
   DATA_LOADING_25("Incorrect current CDC operation INSERT/UNDELETE for previous CDC operation INSERT/UPSERT/UNDELETE"),
   DATA_LOADING_26("Unsupported CDC operation '{}'"),
   DATA_LOADING_27("Incorrect next CDC operation UPDATE/REPLACE/DELETE for current CDC operation DELETE"),
   DATA_LOADING_28("Incorrect current CDC operation UPDATE/REPLACE/DELETE for previous CDC operation DELETE"),
   DATA_LOADING_29("Incorrect next CDC operation INSERT/UNDELETE for current CDC operation UPDATE"),
   DATA_LOADING_30("Incorrect current CDC operation INSERT/UNDELETE for previous CDC operation UPDATE"),
   DATA_LOADING_31("Key fields not specified for table '{}'"),
   DATA_LOADING_32("Missing primary key value in JDBC header metadata for key: '{}'"),
   DATA_LOADING_33("Can not get headers from record"),
   DATA_LOADING_34("Can not create a temporary file: '{}'"),
   DATA_LOADING_35("Error found while retrieving Primary Key columns: '{}'"),
   DATA_LOADING_36("CDC Record Consolidation error for table '{}': {}"),
   DATA_LOADING_37("Data Type Conversion error for field '{}' from type '{}' to type '{}'"),
   DATA_LOADING_38("Could not perform COPY INTO query for staging file '{}' and table '{}': {}"),
   DATA_LOADING_39("SQL connection lost: {}"),
   DATA_LOADING_40("During the processing of the file '{}', {} out of the {} records were loaded for table {}"),
   DATA_LOADING_41("During the processing of the file '{}', {} out of the {} records were loaded. \nInformation regarding the first error encountered: {}"),
   DATA_LOADING_42("Failed to create Parquet file: {}"),
   DATA_LOADING_43("Runnable process batch failed: {}"),
   DATA_LOADING_44("Could not cleanup local file '{}': {}"),
   DATA_LOADING_45("Could not cleanup staged file: {}"),
   DATA_LOADING_100("Exception when performing SQL query {}\n: {}");

   private final String msg;

   private DataLoadingErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static DataLoadingErrors[] $values() {
      return new DataLoadingErrors[]{DATA_LOADING_00, DATA_LOADING_01, DATA_LOADING_02, DATA_LOADING_03, DATA_LOADING_04, DATA_LOADING_05, DATA_LOADING_06, DATA_LOADING_07, DATA_LOADING_08, DATA_LOADING_09, DATA_LOADING_10, DATA_LOADING_11, DATA_LOADING_12, DATA_LOADING_13, DATA_LOADING_14, DATA_LOADING_15, DATA_LOADING_16, DATA_LOADING_17, DATA_LOADING_18, DATA_LOADING_19, DATA_LOADING_20, DATA_LOADING_22, DATA_LOADING_23, DATA_LOADING_24, DATA_LOADING_25, DATA_LOADING_26, DATA_LOADING_27, DATA_LOADING_28, DATA_LOADING_29, DATA_LOADING_30, DATA_LOADING_31, DATA_LOADING_32, DATA_LOADING_33, DATA_LOADING_34, DATA_LOADING_35, DATA_LOADING_36, DATA_LOADING_37, DATA_LOADING_38, DATA_LOADING_39, DATA_LOADING_40, DATA_LOADING_41, DATA_LOADING_42, DATA_LOADING_43, DATA_LOADING_44, DATA_LOADING_45, DATA_LOADING_100};
   }
}
