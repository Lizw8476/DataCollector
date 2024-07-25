package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.core.JsonGenerationException;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.ser.impl.ObjectIdWriter;
import com.fasterxml.jackson.databind.ser.std.BeanSerializerBase;
import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RType;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

public class FlatRBeanSerializerModifier extends BeanSerializerModifier {
   private static final ThreadLocal CONTEXT_DATA_TL = ThreadLocal.withInitial(Stack::new);

   public static void addContextData(String name, Object value) {
      if (!((Stack)CONTEXT_DATA_TL.get()).empty()) {
         ((Map)((Stack)CONTEXT_DATA_TL.get()).peek()).put(name, value);
      }

   }

   public JsonSerializer modifySerializer(SerializationConfig config, BeanDescription beanDesc, JsonSerializer serializer) {
      return (JsonSerializer)(RType.class.isAssignableFrom(beanDesc.getBeanClass()) && serializer instanceof BeanSerializerBase ? new RBeanContextData((BeanSerializerBase)serializer) : serializer);
   }

   static class RBeanContextData extends BeanSerializerBase {
      RBeanContextData(BeanSerializerBase source) {
         super(source);
      }

      RBeanContextData(RBeanContextData source, ObjectIdWriter objectIdWriter) {
         super(source, objectIdWriter);
      }

      public BeanSerializerBase withObjectIdWriter(ObjectIdWriter objectIdWriter) {
         return new RBeanContextData(this, objectIdWriter);
      }

      public void serialize(Object bean, JsonGenerator jgen, SerializerProvider provider) throws IOException, JsonGenerationException {
         if (bean instanceof RBean) {
            try {
               Map contextData = new HashMap();
               ((Stack)FlatRBeanSerializerModifier.CONTEXT_DATA_TL.get()).push(contextData);
               jgen.writeStartObject();
               this.serializeFields(bean, jgen, provider);
               Iterator var5 = contextData.entrySet().iterator();

               while(var5.hasNext()) {
                  Map.Entry entry = (Map.Entry)var5.next();
                  jgen.writeObjectField((String)entry.getKey(), entry.getValue());
               }

               jgen.writeEndObject();
            } finally {
               ((Stack)FlatRBeanSerializerModifier.CONTEXT_DATA_TL.get()).pop();
            }
         } else {
            jgen.writeStartObject();
            this.serializeFields(bean, jgen, provider);
            jgen.writeEndObject();
         }

      }

      protected BeanSerializerBase withIgnorals(Set toIgnore) {
         return null;
      }

      protected BeanSerializerBase asArraySerializer() {
         return null;
      }

      public BeanSerializerBase withByNameInclusion(Set toIgnore, Set toInclude) {
         return null;
      }

      public BeanSerializerBase withFilterId(Object filterId) {
         return null;
      }

      protected BeanSerializerBase withProperties(BeanPropertyWriter[] properties, BeanPropertyWriter[] filteredProperties) {
         return null;
      }
   }
}
