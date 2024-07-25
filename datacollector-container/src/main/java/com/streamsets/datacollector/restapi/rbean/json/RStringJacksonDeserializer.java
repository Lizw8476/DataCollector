package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import java.util.function.Function;

public class RStringJacksonDeserializer extends AbstractRValueJacksonDeserializer<String, RString> {
   public RStringJacksonDeserializer() {
      super(RString.class);
   }

   protected Function<JsonNode, String> getConvertIfNotNull() {
      return JsonNode::asText;
   }
}
