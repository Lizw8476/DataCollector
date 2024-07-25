package com.streamsets.stage.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.ArrayList;
import java.util.List;

public class TableKeyBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 10,
      group = "DATA",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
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
