package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RTime;

import javax.validation.constraints.Null;
import java.util.function.Function;

public class RTimeJacksonDeserializer extends AbstractRValueJacksonDeserializer<Long, RTime> {
   public RTimeJacksonDeserializer() {
      super(RTime.class);
   }

   protected Function<JsonNode, Long> getConvertIfNotNull() {
      return JsonNode::asLong;
   }
}
