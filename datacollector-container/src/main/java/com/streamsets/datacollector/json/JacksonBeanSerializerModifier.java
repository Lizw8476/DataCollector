package com.streamsets.datacollector.json;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.ser.PropertyWriter;
import com.streamsets.pipeline.api.ext.json.JsonRule;

public class JacksonBeanSerializerModifier extends BeanSerializerModifier {
   public JsonSerializer modifySerializer(SerializationConfig configuration, BeanDescription description, JsonSerializer serializer) {
      serializer.properties().forEachRemaining((wr) -> {
         PropertyWriter writer = (PropertyWriter)wr;
         JsonRule annotation = (JsonRule)writer.getAnnotation(JsonRule.class);
         if (annotation != null && writer instanceof BeanPropertyWriter) {
            ((BeanPropertyWriter)writer).assignSerializer(this.createSerializer(annotation, description.getBeanClass()));
         }

      });
      return serializer;
   }

   @JsonFormat
   private JsonSerializer createSerializer(JsonRule annotation, Class type) {
      return new JacksonCustomSerializer(type, JsonRuleHelper.build(annotation));
   }
}
