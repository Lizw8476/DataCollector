package com.streamsets.datacollector.inspector.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class HealthReport {
   private final String reportTime;
   private final long elapsedTime;
   private final List categories;
   private final HealthHostInformation hostInformation;

   public String getReportTime() {
      return this.reportTime;
   }

   public long getElapsedTime() {
      return this.elapsedTime;
   }

   public List getCategories() {
      return this.categories;
   }

   public HealthHostInformation getHostInformation() {
      return this.hostInformation;
   }

   @JsonCreator
   public HealthReport(@JsonProperty("reportTime") String reportTime, @JsonProperty("elapsedTime") long elapsedTime, @JsonProperty("results") List categories, @JsonProperty("hostInformation") HealthHostInformation hostInformation) {
      this.reportTime = reportTime;
      this.elapsedTime = elapsedTime;
      this.categories = categories;
      this.hostInformation = hostInformation;
   }
}
