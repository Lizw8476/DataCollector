package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.ext.json.JsonModel;
import java.io.IOException;
import java.util.Map;

public class JacksonJsonMapperBasic extends JacksonJsonMapper {
   protected static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

   protected ObjectMapper mapper() {
      return OBJECT_MAPPER;
   }

   public String writeValueAsString(Object value) throws IOException {
      return this.writeValueAsString(value, null);
   }

   public String writeValueAsString(Object value, Map parameters) throws IOException {
      return this.mapper().writeValueAsString(value);
   }

   public byte[] writeValueAsBytes(Object value) throws IOException {
      return this.writeValueAsBytes(value, null);
   }

   public byte[] writeValueAsBytes(Object value, Map parameters) throws IOException {
      return this.mapper().writeValueAsBytes(value);
   }

   public Object readValue(String content, Class valueType) throws IOException {
      return this.readValue((String)content, valueType, null);
   }

   public Object readValue(String content, Class valueType, Map parameters) throws IOException {
      return this.mapper().readValue(content, valueType);
   }

   public Object readValue(byte[] content, Class valueType) throws IOException {
      return this.readValue((byte[])content, valueType, null);
   }

   public Object readValue(byte[] content, Class valueType, Map parameters) throws IOException {
      return this.mapper().readValue(content, valueType);
   }

   public Object convertValue(Object fromValue, Class valueType) {
      return this.mapper().convertValue(fromValue, valueType);
   }

   public JsonModel loadValue(String content) throws IOException {
      try {
         return new JacksonJsonModelBasic(this.mapper().readTree(content));
      } catch (IOException var3) {
         return null;
      }
   }

   public JsonModel loadValue(byte[] content) throws IOException {
      try {
         return new JacksonJsonModelBasic(this.mapper().readTree(content));
      } catch (IOException var3) {
         return null;
      }
   }
}
