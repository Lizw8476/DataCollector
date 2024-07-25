package com.streamsets.pipeline.lib.datawarehouse.error;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum AzureDataWarehouseErrors implements ErrorCode {
   AZURE_DATA_WAREHOUSE_00("Could not perform SQL operation: {}"),
   AZURE_DATA_WAREHOUSE_01("Record does not have row fieldPath '{}'"),
   AZURE_DATA_WAREHOUSE_02("Field '{}' must be a MAP or LIST_MAP"),
   AZURE_DATA_WAREHOUSE_03("Field '{}' type '{}' cannot be converted to an Azure Synapse column type"),
   AZURE_DATA_WAREHOUSE_04("Missing field '{}'"),
   AZURE_DATA_WAREHOUSE_05("Field '{}' has invalid type '{}', Azure Synapse column type is '{}'"),
   AZURE_DATA_WAREHOUSE_06("Could not serialize row: {}"),
   AZURE_DATA_WAREHOUSE_07("{} cannot be null"),
   AZURE_DATA_WAREHOUSE_08("Could not create SQL DataSource: {}"),
   AZURE_DATA_WAREHOUSE_09("Could not merge staged file '{}': {}"),
   AZURE_DATA_WAREHOUSE_10("Azure Synapse runnable process batch failed: {}"),
   AZURE_DATA_WAREHOUSE_11("InterruptedException when attempting to wait for all Azure Synapse runnables to complete, after context was stopped: {}"),
   AZURE_DATA_WAREHOUSE_12("Reject option value cannot be bigger than 100 when reject type is percentage"),
   AZURE_DATA_WAREHOUSE_13("Destination table does not exist: {}"),
   AZURE_DATA_WAREHOUSE_14("Could not obtain any valid '{}'"),
   AZURE_DATA_WAREHOUSE_15("Can't partition table by non-existent column {}"),
   AZURE_DATA_WAREHOUSE_16("Can't distribute table on non-existent column {}"),
   AZURE_DATA_WAREHOUSE_17("Can't distribute table on more than 8 columns"),
   AZURE_DATA_WAREHOUSE_18("Each list of key columns must be associated with a table"),
   AZURE_DATA_WAREHOUSE_19("Invalid table name: '{}'"),
   AZURE_DATA_WAREHOUSE_20("CDC data is only supported for Standalone pipeline execution mode"),
   AZURE_DATA_WAREHOUSE_21("CDC data is only supported for single-threaded pipelines"),
   AZURE_DATA_WAREHOUSE_22("Could not merge staged file '{}': {}"),
   AZURE_DATA_WAREHOUSE_23("Could not copy staged file '{}': {}"),
   AZURE_DATA_WAREHOUSE_24("Create temporary table '{}' failed: {}"),
   AZURE_DATA_WAREHOUSE_25("The current CDC operation is INSERT/UPSERT/UNDELETE. A subsequent record has an invalid CDC operation (INSERT,UNDELETE) for the same record"),
   AZURE_DATA_WAREHOUSE_26("Invalid CDC operation (INSERT/UNDELETE) since the previous CDC operation inserted the record"),
   AZURE_DATA_WAREHOUSE_27("Unsupported CDC operation '{}'"),
   AZURE_DATA_WAREHOUSE_28("The current CDC operation is DELETE. A subsequent record has an invalid CDC operation (UPDATE, REPLACE, OR DELETE) for the same record."),
   AZURE_DATA_WAREHOUSE_29("Invalid CDC operation (UPDATE, REPLACE, OR DELETE) since the previous CDC operation deleted the record"),
   AZURE_DATA_WAREHOUSE_30("The current CDC operation is update. A subsequent record has an invalid CDC operation (INSERT or UNDELETE) for the same record."),
   AZURE_DATA_WAREHOUSE_31("Invalid CDC operation (INSERT or UNDELETE) since the previous CDC operation updated the record."),
   AZURE_DATA_WAREHOUSE_32("CDC record is missing the '{}' key field"),
   AZURE_DATA_WAREHOUSE_33("Key fields not specified for table '{}'"),
   AZURE_DATA_WAREHOUSE_34("Partition and Distribution Table Condition must be a valid expression"),
   AZURE_DATA_WAREHOUSE_35("Error when getting Table Definition from cache for table '{}': {}"),
   AZURE_DATA_WAREHOUSE_40("No matching column found for fields: {}"),
   AZURE_DATA_WAREHOUSE_41("Column Name cannot be empty for a column definition in the table column list"),
   AZURE_DATA_WAREHOUSE_42("Scale value cannot be bigger than precision value"),
   AZURE_DATA_WAREHOUSE_43("Table '{}' column '{}' unsupported type '{}'"),
   AZURE_DATA_WAREHOUSE_44("Table Auto Create is not set and table '{}' does not exist"),
   AZURE_DATA_WAREHOUSE_45("Invalid Azure Synapse table reference associated with the record: {}"),
   AZURE_DATA_WAREHOUSE_46("Error trying to evaluate table or schema name: '{}'"),
   AZURE_DATA_WAREHOUSE_47("Error trying to get table from table definition store: '{}'"),
   AZURE_DATA_WAREHOUSE_50("Authentication error in Azure Synapse"),
   AZURE_DATA_WAREHOUSE_51("Could not find Azure Synapse Server: {}"),
   AZURE_DATA_WAREHOUSE_52("Could not find database: {}"),
   AZURE_DATA_WAREHOUSE_53("Can't connect to Azure Synapse if the instance is paused"),
   AZURE_DATA_WAREHOUSE_54("Can't retrieve Distribution Columns: {}"),
   AZURE_DATA_WAREHOUSE_55("Record has incorrect JDBC primary key header {}."),
   AZURE_DATA_WAREHOUSE_56("Key fields not specified for table '{}'"),
   AZURE_DATA_WAREHOUSE_57("Missing primary key value in JDBC header metadata for key: '{}'");

   private final String msg;

   private AzureDataWarehouseErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static AzureDataWarehouseErrors[] $values() {
      return new AzureDataWarehouseErrors[]{AZURE_DATA_WAREHOUSE_00, AZURE_DATA_WAREHOUSE_01, AZURE_DATA_WAREHOUSE_02, AZURE_DATA_WAREHOUSE_03, AZURE_DATA_WAREHOUSE_04, AZURE_DATA_WAREHOUSE_05, AZURE_DATA_WAREHOUSE_06, AZURE_DATA_WAREHOUSE_07, AZURE_DATA_WAREHOUSE_08, AZURE_DATA_WAREHOUSE_09, AZURE_DATA_WAREHOUSE_10, AZURE_DATA_WAREHOUSE_11, AZURE_DATA_WAREHOUSE_12, AZURE_DATA_WAREHOUSE_13, AZURE_DATA_WAREHOUSE_14, AZURE_DATA_WAREHOUSE_15, AZURE_DATA_WAREHOUSE_16, AZURE_DATA_WAREHOUSE_17, AZURE_DATA_WAREHOUSE_18, AZURE_DATA_WAREHOUSE_19, AZURE_DATA_WAREHOUSE_20, AZURE_DATA_WAREHOUSE_21, AZURE_DATA_WAREHOUSE_22, AZURE_DATA_WAREHOUSE_23, AZURE_DATA_WAREHOUSE_24, AZURE_DATA_WAREHOUSE_25, AZURE_DATA_WAREHOUSE_26, AZURE_DATA_WAREHOUSE_27, AZURE_DATA_WAREHOUSE_28, AZURE_DATA_WAREHOUSE_29, AZURE_DATA_WAREHOUSE_30, AZURE_DATA_WAREHOUSE_31, AZURE_DATA_WAREHOUSE_32, AZURE_DATA_WAREHOUSE_33, AZURE_DATA_WAREHOUSE_34, AZURE_DATA_WAREHOUSE_35, AZURE_DATA_WAREHOUSE_40, AZURE_DATA_WAREHOUSE_41, AZURE_DATA_WAREHOUSE_42, AZURE_DATA_WAREHOUSE_43, AZURE_DATA_WAREHOUSE_44, AZURE_DATA_WAREHOUSE_45, AZURE_DATA_WAREHOUSE_46, AZURE_DATA_WAREHOUSE_47, AZURE_DATA_WAREHOUSE_50, AZURE_DATA_WAREHOUSE_51, AZURE_DATA_WAREHOUSE_52, AZURE_DATA_WAREHOUSE_53, AZURE_DATA_WAREHOUSE_54, AZURE_DATA_WAREHOUSE_55, AZURE_DATA_WAREHOUSE_56, AZURE_DATA_WAREHOUSE_57};
   }
}
