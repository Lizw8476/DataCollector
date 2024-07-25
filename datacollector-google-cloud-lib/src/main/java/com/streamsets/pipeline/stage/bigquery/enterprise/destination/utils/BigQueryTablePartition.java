package com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils;

import com.google.cloud.bigquery.TimePartitioning;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.PartitionType;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.PartitionTypeChooserValues;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.TimePartitionTypeChooserValues;

public class BigQueryTablePartition {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Default Partition",
      description = "If no other specific configuration matches dataset and table, this partition configuration will be used.",
      displayPosition = 216,
      group = "DESTINATION"
   )
   public boolean defaultPartition;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Dataset",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "defaultPartition",
   triggeredByValues = {"false"}
)}
   )
   public String dataset;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "defaultPartition",
   triggeredByValues = {"false"}
)}
   )
   public String table;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Partition Type",
      defaultValue = "INGESTION",
      displayPosition = 216,
      group = "DESTINATION"
   )
   @ValueChooserModel(PartitionTypeChooserValues.class)
   public PartitionType partitionType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Column",
      description = "The data type of the Column specified must match the partition type chosen.",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionType",
   triggeredByValues = {"DATE", "DATETIME", "TIMESTAMP", "INTEGER"}
)}
   )
   public String columnName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Time Partition Type",
      displayPosition = 216,
      defaultValue = "MONTH",
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionType",
   triggeredByValues = {"DATE", "DATETIME", "TIMESTAMP", "INGESTION"}
)}
   )
   @ValueChooserModel(TimePartitionTypeChooserValues.class)
   public TimePartitioning.Type timePartitionType;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Time Partition Expiration",
      defaultValue = "0",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionType",
   triggeredByValues = {"DATE", "DATETIME", "TIMESTAMP", "INGESTION"}
)}
   )
   public long timePartitionExpiration;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Integer Partition Start",
      defaultValue = "-1000",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionType",
   triggeredByValues = {"INTEGER"}
)}
   )
   public long integerPartitionStart;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Integer Partition Step",
      defaultValue = "100",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionType",
   triggeredByValues = {"INTEGER"}
)}
   )
   public long integerPartitionStep;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Integer Partition End",
      defaultValue = "1000",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionType",
   triggeredByValues = {"INTEGER"}
)}
   )
   public long integerPartitionEnd;

   public BigQueryTablePartition(String datasetName, String tableName, String columnName) {
      this.dataset = datasetName;
      this.table = tableName;
      this.columnName = columnName;
   }

   public BigQueryTablePartition() {
   }

   public boolean isDefaultPartition() {
      return this.defaultPartition;
   }

   public String getDataset() {
      return this.dataset;
   }

   public String getTable() {
      return this.table;
   }

   public String getTableReference() {
      return this.isDefaultPartition() ? "streamsets_default_partition_column_for_EL_tables" : this.dataset + "." + this.table;
   }

   public PartitionType getPartitionType() {
      return this.partitionType;
   }

   public String getColumnName() {
      return this.columnName;
   }

   public String getTimePartitionType() {
      return this.timePartitionType.toString();
   }

   public long getTimePartitionExpiration() {
      return this.timePartitionExpiration;
   }

   public long getIntegerPartitionStart() {
      return this.integerPartitionStart;
   }

   public long getIntegerPartitionStep() {
      return this.integerPartitionStep;
   }

   public long getIntegerPartitionEnd() {
      return this.integerPartitionEnd;
   }
}
