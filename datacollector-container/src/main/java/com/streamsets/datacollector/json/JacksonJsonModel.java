package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.pipeline.api.ext.json.JsonModel;

public abstract class JacksonJsonModel implements JsonModel {
   protected final JsonNode tree;

   protected JacksonJsonModel(JsonNode tree) {
      this.tree = tree;
   }

   public String getKeyTextValue(String key) {
      JsonNode node = this.tree.findValue(key);
      return node == null ? null : node.textValue();
   }
}
