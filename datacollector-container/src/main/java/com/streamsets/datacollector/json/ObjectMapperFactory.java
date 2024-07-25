package com.streamsets.datacollector.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.streamsets.datacollector.credential.ClearCredentialValue;
import com.streamsets.datacollector.event.json.DynamicPreviewEventJson;
import com.streamsets.datacollector.event.json.customdeserializer.DynamicPreviewEventDeserializer;
import com.streamsets.datacollector.http.GroupsInScopeFilter;
import com.streamsets.datacollector.record.FieldDeserializer;
import com.streamsets.datacollector.restapi.bean.FieldJson;
import com.streamsets.datacollector.restapi.rbean.json.RJson;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.ZonedDateTime;

public class ObjectMapperFactory {
   private static final ObjectMapper OBJECT_MAPPER = create(true);
   private static final ObjectMapper OBJECT_MAPPER_ONE_LINE = create(false);
   private ObjectMapperFactory() {
   }

   private static ObjectMapper create(boolean indent) {
      ObjectMapper objectMapper = MetricsObjectMapperFactory.create(indent);
      SimpleModule module = new SimpleModule();
      module.addDeserializer(FieldJson.class, new FieldDeserializer());
      module.addDeserializer(ErrorMessage.class, new ErrorMessageDeserializer());
      module.addSerializer(ClearCredentialValue.class, new ClearCredentialValueSerializer());
      module.addSerializer(ZonedDateTime.class, new ZonedDateTimeSerializer());
      module.addDeserializer(DynamicPreviewEventJson.class, new DynamicPreviewEventDeserializer());
      RJson.configureRJson(objectMapper);
      objectMapper.registerModule(module);
      return objectMapper;
   }

   public static ObjectMapper get() {
      return OBJECT_MAPPER;
   }

   public static ObjectMapper getOneLine() {
      return OBJECT_MAPPER_ONE_LINE;
   }

   public static String getCallerClassName() {
      // 获取当前线程的堆栈追踪
      StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
      // 跳过getStackTrace、getCallerClassName等内部调用的方法
      int i = 3; // 可能需要根据具体情况调整这个数字
      // 返回上级类名
      return stackTrace[i].getClassName();
   }
}
