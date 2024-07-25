package com.streamsets.datacollector.alerts;

import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.ObserverException;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.el.RecordEL;

public class AlertsUtil {
   private static final String ALERT_PREFIX = "alert.";
   private static final String USER_PREFIX = "user.";

   private AlertsUtil() {
   }

   public static boolean evaluateRecord(Record record, String predicate, ELVariables variables, ELEvaluator elEvaluator) throws ObserverException {
      try {
         RecordEL.setRecordInContext(variables, record);
         return (Boolean)elEvaluator.eval(variables, predicate, Boolean.class);
      } catch (Exception var5) {
         throw new ObserverException(ContainerError.CONTAINER_0400, new Object[]{predicate, record.getHeader().getSourceId(), var5.toString(), var5});
      }
   }

   public static boolean evaluateExpression(String predicate, ELVariables variables, ELEvaluator elEvaluator) throws ObserverException {
      try {
         return (Boolean)elEvaluator.eval(variables, predicate, Boolean.class);
      } catch (Exception var4) {
         throw new ObserverException(ContainerError.CONTAINER_0400, new Object[]{predicate, var4.toString(), var4});
      }
   }

   public static String getAlertGaugeName(String ruleId) {
      return "alert." + ruleId;
   }

   public static String getUserMetricName(String ruleId) {
      return "user." + ruleId;
   }
}
