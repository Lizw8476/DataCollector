package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.masking.PIIMasker;
import org.slf4j.MDC;

public class RestAPIUtils {
   private RestAPIUtils() {
   }

   static void injectPipelineInMDC(String pipeline) {
      MDC.put("s-entity", pipeline);
   }

   static void injectPipelineInMDC(String title, String name) {
      MDC.put("s-entity", PIIMasker.maskIfNeededByDefaultValue(title) + "/" + PIIMasker.maskIfNeededByHash(name));
   }
}
