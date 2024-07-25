package com.streamsets.datacollector.client.model;

public class DriftRuleDefinitionJson {
   private String id;
   private String label;
   private String lane;
   private double samplingPercentage;
   private int samplingRecordsToRetain;
   private String condition;
   private boolean alertEnabled;
   private String alertText;
   private boolean meterEnabled;
   private boolean sendEmail;
   private boolean enabled;
   private long timestamp;
   private Boolean valid = null;

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getLabel() {
      return this.label;
   }

   public void setLabel(String label) {
      this.label = label;
   }

   public String getLane() {
      return this.lane;
   }

   public void setLane(String lane) {
      this.lane = lane;
   }

   public double getSamplingPercentage() {
      return this.samplingPercentage;
   }

   public void setSamplingPercentage(double samplingPercentage) {
      this.samplingPercentage = samplingPercentage;
   }

   public int getSamplingRecordsToRetain() {
      return this.samplingRecordsToRetain;
   }

   public void setSamplingRecordsToRetain(int samplingRecordsToRetain) {
      this.samplingRecordsToRetain = samplingRecordsToRetain;
   }

   public String getCondition() {
      return this.condition;
   }

   public void setCondition(String condition) {
      this.condition = condition;
   }

   public boolean isAlertEnabled() {
      return this.alertEnabled;
   }

   public void setAlertEnabled(boolean alertEnabled) {
      this.alertEnabled = alertEnabled;
   }

   public String getAlertText() {
      return this.alertText;
   }

   public void setAlertText(String alertText) {
      this.alertText = alertText;
   }

   public boolean isMeterEnabled() {
      return this.meterEnabled;
   }

   public void setMeterEnabled(boolean meterEnabled) {
      this.meterEnabled = meterEnabled;
   }

   public boolean isSendEmail() {
      return this.sendEmail;
   }

   public void setSendEmail(boolean sendEmail) {
      this.sendEmail = sendEmail;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   public long getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(long timestamp) {
      this.timestamp = timestamp;
   }

   public Boolean getValid() {
      return this.valid;
   }

   public void setValid(Boolean valid) {
      this.valid = valid;
   }
}
