package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RBoolean;
import java.util.function.Function;

public class RBooleanJacksonDeserializer extends AbstractRValueJacksonDeserializer<Boolean, RBoolean> {
   public RBooleanJacksonDeserializer() {
      super(RBoolean.class);
   }

   protected Function<JsonNode, Boolean> getConvertIfNotNull() {
      return JsonNode::asBoolean;
   }
}
