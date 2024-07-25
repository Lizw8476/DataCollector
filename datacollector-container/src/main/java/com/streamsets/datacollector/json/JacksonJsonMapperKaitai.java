package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.DefaultAccessorNamingStrategy;
import com.streamsets.pipeline.api.ext.json.JsonModel;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class JacksonJsonMapperKaitai extends JacksonJsonMapper {
   protected static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

   protected ObjectMapper mapper() {
      return OBJECT_MAPPER;
   }

   public String writeValueAsString(Object value) throws IOException {
      Map parameters = new HashMap();
      return this.writeValueAsString(value, parameters);
   }

   public String writeValueAsString(Object value, Map parameters) throws IOException {
      return this.mapper().writer().forType(value.getClass()).with(buildContextAttributes(parameters)).writeValueAsString(value);
   }

   public byte[] writeValueAsBytes(Object value) throws IOException {
      Map parameters = new HashMap();
      return this.writeValueAsBytes(value, parameters);
   }

   public byte[] writeValueAsBytes(Object value, Map parameters) throws IOException {
      return this.mapper().writer().forType(value.getClass()).with(buildContextAttributes(parameters)).writeValueAsBytes(value);
   }

   public Object readValue(String content, Class valueType) throws IOException {
      Map parameters = new HashMap();
      return this.readValue((String)content, valueType, parameters);
   }

   public Object readValue(String content, Class valueType, Map parameters) throws IOException {
      return this.mapper().reader().forType(valueType).with(buildContextAttributes(parameters)).readValue(content);
   }

   public Object readValue(byte[] content, Class valueType) throws IOException {
      Map parameters = new HashMap();
      return this.readValue((byte[])content, valueType, parameters);
   }

   public Object convertValue(Object fromValue, Class valueType) throws IllegalArgumentException {
      return this.mapper().convertValue(fromValue, valueType);
   }

   public Object readValue(byte[] content, Class valueType, Map parameters) throws IOException {
      return this.mapper().reader().forType(valueType).with(buildContextAttributes(parameters)).readValue(content);
   }

   public JsonModel loadValue(String content) throws IOException {
      try {
         return new JacksonJsonModelKaitai(this.mapper().readTree(content));
      } catch (IOException var3) {
         return null;
      }
   }

   public JsonModel loadValue(byte[] content) throws IOException {
      try {
         return new JacksonJsonModelKaitai(this.mapper().readTree(content));
      } catch (IOException var3) {
         return null;
      }
   }

   static {
      OBJECT_MAPPER.setAccessorNaming((new DefaultAccessorNamingStrategy.Provider()).withFirstCharAcceptance(true, false).withGetterPrefix(""));
   }
}
