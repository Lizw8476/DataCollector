package com.streamsets.datacollector.json;

import com.codahale.metrics.MetricFilter;
import com.codahale.metrics.json.MetricsModule;
import com.fasterxml.jackson.core.JsonGenerator.Feature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.streamsets.datacollector.metrics.ExtendedMeter;
import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

public class MetricsObjectMapperFactory {
   private static final ObjectMapper METRICS_OBJECT_MAPPER = create(true);
   private static final ObjectMapper METRICS_OBJECT_MAPPER_ONE_LINE = create(false);

   private MetricsObjectMapperFactory() {
   }

   public static ObjectMapper create(boolean indent) {
      ObjectMapper objectMapper = new ObjectMapper();
      objectMapper.configure(Feature.AUTO_CLOSE_TARGET, false);
      objectMapper.configure(com.fasterxml.jackson.core.JsonParser.Feature.AUTO_CLOSE_SOURCE, false);
      objectMapper.registerModule(new MetricsModule(TimeUnit.SECONDS, TimeUnit.SECONDS, false, MetricFilter.ALL));
      SimpleModule module = new SimpleModule();
      module.addSerializer(ExtendedMeter.class, new ExtendedMeterSerializer(TimeUnit.SECONDS));
      module.addSerializer(BigDecimal.class, new ToStringSerializer());
      objectMapper.registerModule(module);
      if (indent) {
         objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
      }

      return objectMapper;
   }

   public static ObjectMapper get() {
      return METRICS_OBJECT_MAPPER;
   }

   public static ObjectMapper getOneLine() {
      return METRICS_OBJECT_MAPPER_ONE_LINE;
   }
}
