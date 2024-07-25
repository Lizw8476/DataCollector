package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RDouble;
import java.util.function.Function;

public class RDoubleJacksonDeserializer extends AbstractRValueJacksonDeserializer<Double, RDouble> {
   public RDoubleJacksonDeserializer() {
      super(RDouble.class);
   }

   protected Function<JsonNode, Double> getConvertIfNotNull() {
      return JsonNode::asDouble;
   }
}
