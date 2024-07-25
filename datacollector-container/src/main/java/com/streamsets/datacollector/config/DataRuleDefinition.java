package com.streamsets.datacollector.config;

public class DataRuleDefinition extends RuleDefinition {
   private final String label;
   private final String lane;
   private final double samplingPercentage;
   private final int samplingRecordsToRetain;
   private final boolean alertEnabled;
   private final ThresholdType thresholdType;
   private final String thresholdValue;
   private final long minVolume;
   private final boolean meterEnabled;

   public DataRuleDefinition(String family, String id, String label, String lane, double samplingPercentage, int samplingRecordsToRetain, String condition, boolean alertEnabled, String alertText, ThresholdType thresholdType, String thresholdValue, long minVolume, boolean meterEnabled, boolean sendEmail, boolean enabled, long timestamp) {
      super(family, id, condition, alertText, sendEmail, enabled, timestamp);
      this.label = label;
      this.lane = lane;
      this.samplingPercentage = samplingPercentage;
      this.samplingRecordsToRetain = samplingRecordsToRetain;
      this.alertEnabled = alertEnabled;
      this.thresholdType = thresholdType;
      this.thresholdValue = thresholdValue;
      this.minVolume = minVolume;
      this.meterEnabled = meterEnabled;
   }

   public DataRuleDefinition(String id, String label, String lane, double samplingPercentage, int samplingRecordsToRetain, String condition, boolean alertEnabled, String alertText, ThresholdType thresholdType, String thresholdValue, long minVolume, boolean meterEnabled, boolean sendEmail, boolean enabled, long timestamp) {
      this("general", id, label, lane, samplingPercentage, samplingRecordsToRetain, condition, alertEnabled, alertText, thresholdType, thresholdValue, minVolume, meterEnabled, sendEmail, enabled, timestamp);
   }

   public String getLabel() {
      return this.label;
   }

   public String getLane() {
      return this.lane;
   }

   public double getSamplingPercentage() {
      return this.samplingPercentage;
   }

   public int getSamplingRecordsToRetain() {
      return this.samplingRecordsToRetain;
   }

   public boolean isAlertEnabled() {
      return this.alertEnabled;
   }

   public ThresholdType getThresholdType() {
      return this.thresholdType;
   }

   public String getThresholdValue() {
      return this.thresholdValue;
   }

   public long getMinVolume() {
      return this.minVolume;
   }

   public boolean isMeterEnabled() {
      return this.meterEnabled;
   }
}
