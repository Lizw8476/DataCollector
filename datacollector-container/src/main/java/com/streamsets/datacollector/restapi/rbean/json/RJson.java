package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.streamsets.datacollector.restapi.rbean.json.swagger.RJsonModelConverter;
import com.streamsets.datacollector.restapi.rbean.lang.BaseMsg;
import com.streamsets.datacollector.restapi.rbean.lang.RBoolean;
import com.streamsets.datacollector.restapi.rbean.lang.RChar;
import com.streamsets.datacollector.restapi.rbean.lang.RDate;
import com.streamsets.datacollector.restapi.rbean.lang.RDatetime;
import com.streamsets.datacollector.restapi.rbean.lang.RDecimal;
import com.streamsets.datacollector.restapi.rbean.lang.RDouble;
import com.streamsets.datacollector.restapi.rbean.lang.REnum;
import com.streamsets.datacollector.restapi.rbean.lang.RLong;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.lang.RText;
import com.streamsets.datacollector.restapi.rbean.lang.RTime;
import com.streamsets.datacollector.restapi.rbean.lang.RValue;
import io.swagger.converter.ModelConverters;

public class RJson {
   private static Module createModule() {
      SimpleModule module = new RJsonModule();
      module.addSerializer(RValue.class, new RValueJacksonSerializer());
      module.addDeserializer(RBoolean.class, new RBooleanJacksonDeserializer());
      module.addDeserializer(RChar.class, new RCharJacksonDeserializer());
      module.addDeserializer(RDate.class, new RDateJacksonDeserializer());
      module.addDeserializer(RDatetime.class, new RDatetimeJacksonDeserializer());
      module.addDeserializer(RDecimal.class, new RDecimalJacksonDeserializer());
      module.addDeserializer(RDouble.class, new RDoubleJacksonDeserializer());
      module.addDeserializer(REnum.class, new REnumJacksonDeserializer());
      module.addDeserializer(RLong.class, new RLongJacksonDeserializer());
      module.addDeserializer(RString.class, new RStringJacksonDeserializer());
      module.addDeserializer(RText.class, new RTextJacksonDeserializer());
      module.addDeserializer(RTime.class, new RTimeJacksonDeserializer());
      module.addDeserializer(BaseMsg.class, new BaseMsgJacksonDeserializer());
      return module;
   }

   public static ObjectMapper configureRJson(ObjectMapper objectMapper) {
      objectMapper.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
      objectMapper.registerModule(createModule());
      return objectMapper;
   }

   public static void configureRJsonForSwagger(ObjectMapper objectMapper) {
      configureRJson(objectMapper);
      ModelConverters.getInstance().addConverter(new RJsonModelConverter(objectMapper));
   }

   private static class RJsonModule extends SimpleModule {
      public void setupModule(Module.SetupContext context) {
         context.addBeanSerializerModifier(new FlatRBeanSerializerModifier());
         super.setupModule(context);
      }
   }
}
