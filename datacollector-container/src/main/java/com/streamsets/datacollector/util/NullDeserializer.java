package com.streamsets.datacollector.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

public class NullDeserializer extends JsonDeserializer {
   public java.lang.Object deserialize(JsonParser jp, DeserializationContext ctxt) {
      return null;
   }

   public static class Object extends NullDeserializer {
   }
}
