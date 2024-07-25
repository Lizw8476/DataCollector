package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.DayLightSavingTimeHaltReason;

public class DayLightSavingTimeAnalysis {
   private boolean criticalZone = false;
   private boolean criticalInstant = false;
   private boolean criticalWindow = false;
   private DayLightSavingTimeGap leftTimeGap;
   private DayLightSavingTimeGap rightTimeGap;
   private DayLightSavingTimeGap actualTimeGap;
   private LocalDateTimeWindow actualTimeWindow;
   private LocalDateTimeWindow wrapperTimeWindow;
   private DayLightSavingTimeHaltReason haltReason;
   private long haltTime = 0L;

   public boolean isCriticalZone() {
      return this.criticalZone;
   }

   public void setCriticalZone(boolean criticalZone) {
      this.criticalZone = criticalZone;
   }

   public boolean isCriticalInstant() {
      return this.criticalInstant;
   }

   public void setCriticalInstant(boolean criticalInstant) {
      this.criticalInstant = criticalInstant;
   }

   public boolean isCriticalWindow() {
      return this.criticalWindow;
   }

   public void setCriticalWindow(boolean criticalWindow) {
      this.criticalWindow = criticalWindow;
   }

   public DayLightSavingTimeGap getLeftTimeGap() {
      return this.leftTimeGap;
   }

   public void setLeftTimeGap(DayLightSavingTimeGap leftTimeGap) {
      this.leftTimeGap = leftTimeGap;
   }

   public DayLightSavingTimeGap getRightTimeGap() {
      return this.rightTimeGap;
   }

   public void setRightTimeGap(DayLightSavingTimeGap rightTimeGap) {
      this.rightTimeGap = rightTimeGap;
   }

   public DayLightSavingTimeGap getActualTimeGap() {
      return this.actualTimeGap;
   }

   public void setActualTimeGap(DayLightSavingTimeGap actualTimeGap) {
      this.actualTimeGap = actualTimeGap;
   }

   public LocalDateTimeWindow getActualTimeWindow() {
      return this.actualTimeWindow;
   }

   public DayLightSavingTimeAnalysis setActualTimeWindow(LocalDateTimeWindow actualTimeWindow) {
      this.actualTimeWindow = actualTimeWindow;
      return this;
   }

   public LocalDateTimeWindow getWrapperTimeWindow() {
      return this.wrapperTimeWindow;
   }

   public DayLightSavingTimeAnalysis setWrapperTimeWindow(LocalDateTimeWindow wrapperTimeWindow) {
      this.wrapperTimeWindow = wrapperTimeWindow;
      return this;
   }

   public DayLightSavingTimeHaltReason getHaltReason() {
      return this.haltReason;
   }

   public void setHaltReason(DayLightSavingTimeHaltReason haltReason) {
      this.haltReason = haltReason;
   }

   public long getHaltTime() {
      return this.haltTime;
   }

   public void setHaltTime(long haltTime) {
      this.haltTime = haltTime;
   }

   public String toString() {
      return "criticalZone" + '=' + '\'' + this.isCriticalZone() + '\'' + ',' + "criticalInstant" + '=' + '\'' + this.isCriticalInstant() + '\'' + ',' + "criticalWindow" + '=' + '\'' + this.isCriticalWindow() + '\'' + ',' + "lefTimeGap" + '=' + '\'' + this.getLeftTimeGap() + '\'' + ',' + "rightTimeGap" + '=' + '\'' + this.getRightTimeGap() + '\'' + ',' + "actualTimeGap" + '=' + '\'' + this.getActualTimeGap() + '\'' + ',' + "actualTimeWindow" + '=' + '\'' + this.getActualTimeWindow() + '\'' + ',' + "wrapperTimeWindow" + '=' + '\'' + this.getWrapperTimeWindow() + '\'' + ',' + "haltReason" + '=' + '\'' + this.getHaltReason() + '\'' + ',' + "haltTime" + '=' + '\'' + this.getHaltTime() + '\'';
   }
}
