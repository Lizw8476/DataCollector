package com.streamsets.datacollector.json;

import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.streamsets.pipeline.api.ext.json.JsonModel;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class JacksonJsonMapperRich extends JacksonJsonMapper {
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

   public Object readValue(byte[] content, Class valueType, Map parameters) throws IOException {
      return this.mapper().reader().forType(valueType).with(buildContextAttributes(parameters)).readValue(content);
   }

   public Object convertValue(Object fromValue, Class valueType) {
      return this.mapper().convertValue(fromValue, valueType);
   }

   public JsonModel loadValue(String content) throws IOException {
      try {
         return new JacksonJsonModelRich(this.mapper().readTree(content));
      } catch (IOException var3) {
         return null;
      }
   }

   public JsonModel loadValue(byte[] content) throws IOException {
      try {
         return new JacksonJsonModelRich(this.mapper().readTree(content));
      } catch (IOException var3) {
         return null;
      }
   }

   static {
      OBJECT_MAPPER.findAndRegisterModules().enable(SerializationFeature.WRITE_DATE_TIMESTAMPS_AS_NANOSECONDS).enable(SerializationFeature.WRITE_DATES_WITH_ZONE_ID).disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).enable(DeserializationFeature.READ_DATE_TIMESTAMPS_AS_NANOSECONDS).disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE).disable(SerializationFeature.FAIL_ON_EMPTY_BEANS).setSerializationInclusion(Include.NON_EMPTY).registerModule(new SimpleModule() {
         public void setupModule(Module.SetupContext context) {
            super.setupModule(context);
            context.addBeanSerializerModifier(new JacksonBeanSerializerModifier());
         }
      }).registerModule(new SimpleModule() {
         public void setupModule(Module.SetupContext context) {
            super.setupModule(context);
            context.addBeanDeserializerModifier(new JacksonBeanDeserializerModifier());
         }
      }).setAnnotationIntrospector(new JacksonJsonSieve()).setVisibility(OBJECT_MAPPER.getSerializationConfig().getDefaultVisibilityChecker().withFieldVisibility(Visibility.ANY).withGetterVisibility(Visibility.NONE).withSetterVisibility(Visibility.NONE).withCreatorVisibility(Visibility.NONE)).setVisibility(OBJECT_MAPPER.getDeserializationConfig().getDefaultVisibilityChecker().withFieldVisibility(Visibility.ANY).withGetterVisibility(Visibility.NONE).withSetterVisibility(Visibility.NONE).withCreatorVisibility(Visibility.NONE));
   }
}
