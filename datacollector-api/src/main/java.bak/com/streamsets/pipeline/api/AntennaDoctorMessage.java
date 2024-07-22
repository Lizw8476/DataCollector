package com.streamsets.pipeline.api;

public class AntennaDoctorMessage {
   private final String summary;
   private final String description;

   public AntennaDoctorMessage(String summary, String description) {
      this.summary = summary;
      this.description = description;
   }

   public String getSummary() {
      return this.summary;
   }

   public String getDescription() {
      return this.description;
   }
}
