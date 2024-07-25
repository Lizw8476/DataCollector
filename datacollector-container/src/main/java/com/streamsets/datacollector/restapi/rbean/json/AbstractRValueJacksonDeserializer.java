package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.streamsets.datacollector.restapi.rbean.lang.RValue;
import java.io.IOException;
import java.util.function.Function;

public abstract class AbstractRValueJacksonDeserializer<V, R extends RValue<R, V>> extends StdDeserializer<R> {
   public AbstractRValueJacksonDeserializer(Class<R> vc) {
      super(vc);
   }

   public R deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
      JsonNode jsonContainer = (JsonNode)jsonParser.getCodec().readTree(jsonParser);
      return this.createRValue(jsonContainer, deserializationContext).setScrubbed(this.isScrubbed(jsonContainer, deserializationContext));
   }

   public R getNullValue(DeserializationContext ctxt) throws JsonMappingException {
      return this.createRValue();
   }

   protected boolean isScrubbed(JsonNode jsonValue, DeserializationContext deserializationContext) {
      boolean scrubbed = jsonValue.isArray() && jsonValue.size() == 1 && "********".equals(jsonValue.get(0).asText());
      return scrubbed;
   }

   protected R createRValue() {
      try {
         return (R)this.handledType().getConstructor().newInstance();
      } catch (Exception var2) {
         throw new RuntimeException("Should never happen: " + var2);
      }
   }

   protected abstract Function<JsonNode, V> getConvertIfNotNull();

   protected JsonNode getNodeValue(JsonNode container, DeserializationContext deserializationContext) throws IOException {
      return container;
   }

   protected V convertIfNotNull(JsonNode container, DeserializationContext deserializationContext, Function<JsonNode, V> converter) throws IOException {
      JsonNode jsonValue = this.getNodeValue(container, deserializationContext);
      return jsonValue.isNull() ? null : converter.apply(jsonValue);
   }

   protected R createRValue(JsonNode container, DeserializationContext deserializationContext) throws IOException {
      return this.createRValue().setValue(this.convertIfNotNull(container, deserializationContext, this.getConvertIfNotNull()));
   }
}
