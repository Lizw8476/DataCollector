package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.streamsets.datacollector.restapi.rbean.lang.BaseMsg;
import com.streamsets.datacollector.restapi.rbean.lang.RValue;
import java.io.IOException;

public class BaseMsgJacksonDeserializer<M extends BaseMsg<M>> extends StdDeserializer<M> {
   public BaseMsgJacksonDeserializer() {
      super(RValue.class);
   }

   public M deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
      jsonParser.getCodec().readTree(jsonParser);
      return null;
   }
}
