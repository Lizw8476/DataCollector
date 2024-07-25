package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RDate;
import java.util.function.Function;

public class RDateJacksonDeserializer extends AbstractRValueJacksonDeserializer<Long, RDate> {
   public RDateJacksonDeserializer() {
      super(RDate.class);
   }

   protected Function<JsonNode, Long> getConvertIfNotNull() {
      return JsonNode::asLong;
   }
}
