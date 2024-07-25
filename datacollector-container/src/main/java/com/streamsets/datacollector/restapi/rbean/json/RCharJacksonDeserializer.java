package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RChar;
import java.util.function.Function;

public class RCharJacksonDeserializer extends AbstractRValueJacksonDeserializer<Character, RChar> {
   public RCharJacksonDeserializer() {
      super(RChar.class);
   }

   protected Function<JsonNode, Character> getConvertIfNotNull() {
      return (n) -> {
         return n.asText().isEmpty() ? null : n.asText().charAt(0);
      };
   }
}
