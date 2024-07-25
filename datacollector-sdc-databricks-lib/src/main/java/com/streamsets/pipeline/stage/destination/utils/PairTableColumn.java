package com.streamsets.pipeline.stage.destination.utils;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class PairTableColumn {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 216,
      group = "DESTINATION"
   )
   public String tableName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Column",
      displayPosition = 216,
      group = "DESTINATION"
   )
   public String columnName;

   public PairTableColumn(String tableName, String columnName) {
      this.tableName = tableName;
      this.columnName = columnName;
   }

   public PairTableColumn() {
   }
}
