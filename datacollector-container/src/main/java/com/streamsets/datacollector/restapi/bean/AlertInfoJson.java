package com.streamsets.datacollector.restapi.bean;

import com.codahale.metrics.Gauge;
import com.streamsets.datacollector.config.RuleDefinition;
import com.streamsets.datacollector.execution.alerts.AlertInfo;

public class AlertInfoJson {
   private final AlertInfo alertInfo;

   public AlertInfoJson(AlertInfo alertInfo) {
      this.alertInfo = alertInfo;
   }

   public String getPipelineName() {
      return this.alertInfo.getPipelineName();
   }

   public RuleDefinition getRuleDefinition() {
      return this.alertInfo.getRuleDefinition();
   }

   public Gauge getGauge() {
      return this.alertInfo.getGauge();
   }
}
