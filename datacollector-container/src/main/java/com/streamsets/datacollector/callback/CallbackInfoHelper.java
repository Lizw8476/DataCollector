package com.streamsets.datacollector.callback;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CallbackInfoHelper {
   private static final Logger LOG = LoggerFactory.getLogger(CallbackInfoHelper.class);
   private final CallbackInfo callbackInfo;
   private MetricRegistryJson metricRegistryJson;

   CallbackInfoHelper(CallbackInfo callbackInfo) {
      this.callbackInfo = callbackInfo;
   }

   public MetricRegistryJson getMetricRegistryJson() {
      if (this.callbackInfo.getCallbackObjectType() != CallbackObjectType.METRICS) {
         return null;
      } else {
         if (this.metricRegistryJson == null) {
            ObjectMapper objectMapper = ObjectMapperFactory.get();

            try {
               this.metricRegistryJson = (MetricRegistryJson)objectMapper.readValue(this.callbackInfo.getCallbackObject(), MetricRegistryJson.class);
            } catch (IOException var3) {
               LOG.warn("Error while serializing slave callbackObject: , {}", var3.toString(), var3);
            }
         }

         return this.metricRegistryJson;
      }
   }
}
