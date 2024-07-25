package com.streamsets.pipeline.stage.destination.cassandra;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class CassandraFieldMappingConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the incoming record to output.",
      displayPosition = 10
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String field;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Cassandra Column Name",
      description = "The Cassandra column name to write this field to.",
      displayPosition = 20
   )
   public String columnName;

   public CassandraFieldMappingConfig(String field, String columnName) {
      this.field = field;
      this.columnName = columnName;
   }

   public CassandraFieldMappingConfig() {
   }
}
