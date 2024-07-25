package com.streamsets.pipeline.stage.destination.hbase;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import com.streamsets.pipeline.hbase.api.common.producer.StorageTypeChooserValues;

public class HBaseFieldMappingConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Field Path",
      description = "The field path in the incoming record to output",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String columnValue;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Column",
      description = "The column to write this field into. Use format <COLUMNFAMILY>:<QUALIFIER>. The column family must exist",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String columnName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TEXT",
      label = "Storage Type",
      description = "The storage type for column",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(StorageTypeChooserValues.class)
   public StorageType columnStorageType;

   @VisibleForTesting
   HBaseFieldMappingConfig(String columnName, String columnValue, StorageType columnStorageType) {
      this.columnName = columnName;
      this.columnValue = columnValue;
      this.columnStorageType = columnStorageType;
   }

   public HBaseFieldMappingConfig() {
   }
}
