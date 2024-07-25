package com.streamsets.datacollector.rules;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.el.ELEval;

public class AlertInfoEL {
   private static final String ALERT_INFO = "ALERT_INFO";

   private AlertInfoEL() {
   }

   public static void setInfo(String msg) {
      if (ELEval.getVariablesInScope() != null) {
         ELEval.getVariablesInScope().addContextVariable("ALERT_INFO", msg);
      }

   }

   @ElFunction(
      prefix = "alert",
      name = "info",
      description = "Information about the Drift Data rule that triggered the alert"
   )
   public static String info() {
      return (String)ELEval.getVariablesInScope().getContextVariable("ALERT_INFO");
   }
}
