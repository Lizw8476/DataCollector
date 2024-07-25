package com.streamsets.datacollector.config;

public class DriftRuleDefinition extends DataRuleDefinition {
   public DriftRuleDefinition(String id, String label, String lane, double samplingPercentage, int samplingRecordsToRetain, String condition, boolean alertEnabled, String alertText, boolean meterEnabled, boolean sendEmail, boolean enabled, long timestamp) {
      super("drift", id, label, lane, samplingPercentage, samplingRecordsToRetain, condition, alertEnabled, alertText, ThresholdType.COUNT, "0", 1L, meterEnabled, sendEmail, enabled, timestamp);
   }
}
