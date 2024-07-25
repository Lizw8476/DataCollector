package com.streamsets.datacollector.restapi.bean;

import com.streamsets.pipeline.api.AntennaDoctorMessage;

public class AntennaDoctorMessageJson {
   private final AntennaDoctorMessage antennaDoctorMessage;

   public AntennaDoctorMessageJson(AntennaDoctorMessage message) {
      this.antennaDoctorMessage = message;
   }

   public String getSummary() {
      return this.antennaDoctorMessage.getSummary();
   }

   public String getDescription() {
      return this.antennaDoctorMessage.getDescription();
   }
}
