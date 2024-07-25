package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.RDecimal;
import java.math.BigDecimal;
import java.util.function.Function;

public class RDecimalJacksonDeserializer extends AbstractRValueJacksonDeserializer<BigDecimal, RDecimal> {
   public RDecimalJacksonDeserializer() {
      super(RDecimal.class);
   }

   protected Function<JsonNode, BigDecimal> getConvertIfNotNull() {
      return (n) -> {
         return new BigDecimal(n.asText());
      };
   }
}
