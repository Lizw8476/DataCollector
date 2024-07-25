package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.Map;

public class JacksonJsonModelBasic extends JacksonJsonModel {
   protected JacksonJsonModelBasic(JsonNode tree) {
      super(tree);
   }

   public Object readValue(Class valueType) throws IOException {
      return this.readValue(valueType, null);
   }

   public Object readValue(Class valueType, Map parameters) throws IOException {
      return JacksonJsonMapperBasic.OBJECT_MAPPER.treeToValue(this.tree, valueType);
   }

   public Object readValue(Class valueType, Object valueObject) throws IOException {
      throw new UnsupportedOperationException();
   }

   public Object readValue(Class valueType, Object valueObject, Map parameters) throws IOException {
      throw new UnsupportedOperationException();
   }
}
