package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;

public class TableFields {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table Name",
      displayPosition = 10,
      group = "PARSE"
   )
   public String table;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fields",
      description = "Type of fields",
      displayPosition = 10,
      group = "PARSE"
   )
   @ListBeanModel
   public List fields;
}
