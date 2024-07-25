package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RLong;
import java.util.function.Function;

public class RLongJacksonDeserializer extends AbstractRValueJacksonDeserializer<Long, RLong> {
   public RLongJacksonDeserializer() {
      super(RLong.class);
   }

   protected Function<JsonNode, Long> getConvertIfNotNull() {
      return JsonNode::asLong;
   }
}
