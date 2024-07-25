package com.streamsets.datacollector.execution.alerts;

import com.codahale.metrics.Gauge;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.alerts.AlertsUtil;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.config.RuleDefinition;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AlertManagerHelper {
   private static final String CURRENT_VALUE = "currentValue";
   private static final String EXCEPTION_MESSAGE = "exceptionMessage";
   private static final String TIMESTAMP = "timestamp";
   private static final String ALERT_TEXTS = "alertTexts";
   private static final String USER_PREFIX = "user.";

   public static void alertException(String pipelineName, String revision, MetricRegistry metrics, Object value, RuleDefinition ruleDefinition) {
      final Map alertResponse = new HashMap();
      alertResponse.put("exceptionMessage", value);
      Gauge gauge = MetricsConfigurator.getGauge(metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()));
      if (gauge != null) {
         MetricsConfigurator.removeGauge(metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()), pipelineName, revision);
      }

      Gauge alertResponseGauge = new Gauge() {
         public Object getValue() {
            return alertResponse;
         }
      };
      MetricsConfigurator.createGauge(metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()), alertResponseGauge, pipelineName, revision);
   }

   public static void updateAlertGauge(Gauge gauge, Object value, RuleDefinition ruleDefinition) {
      Map alertResponse = (Map)gauge.getValue();
      alertResponse.put("currentValue", value);
      List alertTexts = (List)alertResponse.get("alertTexts");
      alertTexts = new ArrayList(alertTexts);
      updateAlertText(ruleDefinition, alertTexts);
      alertResponse.put("alertTexts", alertTexts);
   }

   private static void updateAlertText(RuleDefinition ruleDefinition, List alertTexts) {
      int size = alertTexts.size();
      String alertText = ruleDefinition.getAlertText();
      if (size > 0) {
         String lastAlertText = (String)alertTexts.get(size - 1);
         if (!lastAlertText.equals(alertText)) {
            alertTexts.add(alertText);
            if (alertTexts.size() > 10) {
               alertTexts.remove(0);
            }
         }
      } else {
         alertTexts.add(alertText);
         if (alertTexts.size() > 10) {
            alertTexts.remove(0);
         }
      }

   }

   public static Gauge createAlertResponseGauge(String pipelineName, String revision, MetricRegistry metrics, Object value, RuleDefinition ruleDefinition) {
      final Map alertResponse = new HashMap();
      alertResponse.put("currentValue", value);
      Gauge alertResponseGauge = new Gauge() {
         public Object getValue() {
            return alertResponse;
         }
      };
      alertResponse.put("timestamp", System.currentTimeMillis());
      List alertTexts = new ArrayList();
      alertTexts.add(ruleDefinition.getAlertText());
      alertResponse.put("alertTexts", alertTexts);
      MetricsConfigurator.createGauge(metrics, AlertsUtil.getAlertGaugeName(ruleDefinition.getId()), alertResponseGauge, pipelineName, revision);
      return alertResponseGauge;
   }

   public static DataRuleDefinition cloneRuleWithResolvedAlertText(DataRuleDefinition def, String alterInfo) {
      return new DataRuleDefinition(def.getFamily(), def.getId(), def.getLabel(), def.getLane(), def.getSamplingPercentage(), def.getSamplingRecordsToRetain(), def.getCondition(), def.isAlertEnabled(), alterInfo, def.getThresholdType(), def.getThresholdValue(), def.getMinVolume(), def.isMeterEnabled(), def.isSendEmail(), def.isAlertEnabled(), def.getTimestamp());
   }

   public static void updateDataRuleMeter(MetricRegistry metrics, DataRuleDefinition dataRuleDefinition, long matchingCount, String pipelineName, String revision) {
      if (dataRuleDefinition.isMeterEnabled() && matchingCount > 0L) {
         Meter meter = MetricsConfigurator.getMeter(metrics, "user." + dataRuleDefinition.getId());
         if (meter == null) {
            meter = MetricsConfigurator.createMeter(metrics, "user." + dataRuleDefinition.getId(), pipelineName, revision);
         }

         ((Meter)meter).mark(matchingCount);
      }

   }
}
