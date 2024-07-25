package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RText;
import java.util.function.Function;

public class RTextJacksonDeserializer extends AbstractRValueJacksonDeserializer<String, RText> {
   public RTextJacksonDeserializer() {
      super(RText.class);
   }

   protected Function<JsonNode, String> getConvertIfNotNull() {
      return JsonNode::asText;
   }
}
