package com.streamsets.pipeline.stage.destination.bigtable;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class BigtableFieldMapping {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Field Path",
      description = "Field path in the incoming record",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String source;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Column",
      description = "The column to write into. Enable Explicit Column Family Mapping and use format <COLUMNFAMILY>:<QUALIFIER> to override the default column family",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String column;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TEXT",
      label = "Storage Type",
      description = "The storage type for column",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(BigtableStorageTypeChooserValues.class)
   public BigtableStorageType storageType;

   @VisibleForTesting
   BigtableFieldMapping(String column, String source, BigtableStorageType storageType) {
      this.column = column;
      this.source = source;
      this.storageType = storageType;
   }

   public BigtableFieldMapping() {
   }
}
