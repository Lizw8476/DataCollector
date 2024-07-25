package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.BeanDeserializer;
import com.fasterxml.jackson.databind.deser.BeanDeserializerModifier;
import com.streamsets.pipeline.api.ext.json.JsonRule;

public class JacksonBeanDeserializerModifier extends BeanDeserializerModifier {
   public JsonDeserializer modifyDeserializer(DeserializationConfig configuration, BeanDescription description, JsonDeserializer deserializer) {
      if (deserializer instanceof BeanDeserializer) {
         ((BeanDeserializer)deserializer).properties().forEachRemaining((writer) -> {
            JsonRule annotation = writer.getAnnotation(JsonRule.class);
            if (annotation != null) {
               ((BeanDeserializer)deserializer).replaceProperty(writer, writer.withValueDeserializer(this.createDeserializer(annotation, description.getBeanClass())));
            }

         });
      }

      return deserializer;
   }

   private JsonDeserializer createDeserializer(JsonRule annotation, Class type) {
      return new JacksonCustomDeserializer(type, JsonRuleHelper.build(annotation));
   }
}
