package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class JacksonJsonModelKaitai extends JacksonJsonModel {
   protected JacksonJsonModelKaitai(JsonNode tree) {
      super(tree);
   }

   public Object readValue(Class valueType) throws IOException {
      Map parameters = new HashMap();
      return this.readValue(valueType, (Map)parameters);
   }

   public Object readValue(Class valueType, Map parameters) throws IOException {
      return JacksonJsonMapperKaitai.OBJECT_MAPPER.reader().forType(valueType).with(JacksonJsonMapper.buildContextAttributes(parameters)).readValue(this.tree);
   }

   public Object readValue(Class valueType, Object valueObject) throws IOException {
      Map parameters = new HashMap();
      return this.readValue(valueType, valueObject, parameters);
   }

   public Object readValue(Class valueType, Object valueObject, Map parameters) throws IOException {
      return JacksonJsonMapperKaitai.OBJECT_MAPPER.readerForUpdating(valueObject).forType(valueType).with(JacksonJsonMapper.buildContextAttributes(parameters)).readValue(this.tree);
   }
}
