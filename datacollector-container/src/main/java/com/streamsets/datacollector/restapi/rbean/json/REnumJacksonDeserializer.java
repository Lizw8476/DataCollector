package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.streamsets.datacollector.restapi.rbean.lang.REnum;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.function.Function;

public class REnumJacksonDeserializer extends AbstractRValueJacksonDeserializer<Enum, REnum<Enum>> {

   public REnumJacksonDeserializer() {
      super((Class<REnum<Enum>>) (Class)REnum.class);
   }

   protected Function<JsonNode, Enum> getConvertIfNotNull() {
      return null;
   }

   Class<Enum> getEnumClass(DeserializationContext deserializationContext) throws IOException {
      String propertyName = null;

      try {
         propertyName = deserializationContext.getParser().getCurrentName();
         return (Class<Enum>)((ParameterizedType)this.getInheritedFieldByName(deserializationContext.getParser().getCurrentValue().getClass(), propertyName).getGenericType()).getActualTypeArguments()[0];
      } catch (Exception var4) {
         throw new IOException(Utils.format("Could not Determine Enum for REnum<> '{}': {}", new Object[]{propertyName, var4}));
      }
   }

   private Field getInheritedFieldByName(Class c, String propertyName) throws Exception {
      Exception firstException = null;

      Field field;
      for(field = null; field == null && c != null; c = c.getSuperclass()) {
         try {
            field = c.getDeclaredField(propertyName);
         } catch (NoSuchFieldException var6) {
            if (firstException == null) {
               firstException = var6;
            }
         }
      }

      if (field == null) {
         throw firstException;
      } else {
         return field;
      }
   }

   protected Enum convertIfNotNull(JsonNode container, DeserializationContext deserializationContext, Function<JsonNode, Enum> converter) throws IOException {
      Enum value = null;
      JsonNode jsonValue = this.getNodeValue(container, deserializationContext);
      if (!jsonValue.isNull()) {
         Class enumClass = this.getEnumClass(deserializationContext);

         try {
            value = Enum.valueOf(enumClass, jsonValue.asText());
         } catch (IllegalArgumentException var8) {
            throw new IOException(Utils.format("Could not parse '{}' as a '{}' enum", new Object[]{jsonValue.asText(), enumClass.getName()}));
         }
      }

      return value;
   }
}
