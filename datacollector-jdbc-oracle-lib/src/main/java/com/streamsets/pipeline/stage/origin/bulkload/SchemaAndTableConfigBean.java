package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SchemaAndTableConfigBean {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Schema Name",
      description = "Name of the schema where the table is located. When empty, Credentials username is used",
      displayPosition = 10,
      group = "JDBC"
   )
   public String schemaName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table Name",
      description = "Name of the table to read",
      displayPosition = 10,
      group = "JDBC"
   )
   public String tableName;

   String getSchema() {
      return this.schemaName;
   }

   String getTable() {
      return this.tableName;
   }
}
