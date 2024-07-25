package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;

public class TableKeyBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 10,
      group = "DATA"
   )
   public String table;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Key Columns",
      displayPosition = 20,
      group = "DATA"
   )
   public List keyColumns = new ArrayList();

   public String getTable() {
      return this.table;
   }

   public List getKeyColumns() {
      return this.keyColumns;
   }
}
