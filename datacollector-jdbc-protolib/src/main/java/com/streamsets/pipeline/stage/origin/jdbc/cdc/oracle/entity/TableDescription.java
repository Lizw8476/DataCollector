package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import java.io.IOException;
import java.util.Map;

public class TableDescription {
   private static final JsonMapper MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
   private final Map columns;
   private final Map primaryKeys;
   private String primaryKeysJson;

   public TableDescription(Map columns, Map primaryKeys) {
      this.columns = columns;
      this.primaryKeys = primaryKeys;
   }

   public Map getColumns() {
      return this.columns;
   }

   public Map getPrimaryKeys() {
      return this.primaryKeys;
   }

   public String getPrimaryKeysJson() {
      return this.primaryKeysJson;
   }

   public TableDescription serialize() throws IOException {
      this.primaryKeysJson = MAPPER.writeValueAsString(this.primaryKeys);
      return this;
   }

   public static final String serialize(Map primaryKeys) throws IOException {
      return MAPPER.writeValueAsString(primaryKeys);
   }

   public static final Map deserialize(String primaryKeysJson) throws IOException {
      return (Map)MAPPER.readValue(primaryKeysJson, Map.class);
   }
}
