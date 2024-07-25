package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RDatetime;
import java.util.function.Function;

public class RDatetimeJacksonDeserializer extends AbstractRValueJacksonDeserializer<Long, RDatetime> {
   public RDatetimeJacksonDeserializer() {
      super(RDatetime.class);
   }

   protected Function<JsonNode, Long> getConvertIfNotNull() {
      return JsonNode::asLong;
   }
}
