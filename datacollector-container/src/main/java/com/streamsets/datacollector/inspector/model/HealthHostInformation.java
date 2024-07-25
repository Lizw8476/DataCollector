package com.streamsets.datacollector.inspector.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class HealthHostInformation {
   private final String operatingSystemDistribution;
   private final String operatingSystemVersion;
   private final int javaVersion;
   private final String timeZone;
   private final String timeOffset;
   public final String uptimeInformation;

   public String getOperatingSystemDistribution() {
      return this.operatingSystemDistribution;
   }

   public String getOperatingSystemVersion() {
      return this.operatingSystemVersion;
   }

   public int getJavaVersion() {
      return this.javaVersion;
   }

   public String getTimeZone() {
      return this.timeZone;
   }

   public String getTimeOffset() {
      return this.timeOffset;
   }

   public String getUptimeInformation() {
      return this.uptimeInformation;
   }

   @JsonCreator
   public HealthHostInformation(@JsonProperty("operatingSystemDistribution") String operatingSystemDistribution, @JsonProperty("operatingSystemVersion") String operatingSystemVersion, @JsonProperty("javaVersion") int javaVersion, @JsonProperty("timeZone") String timeZone, @JsonProperty("timeOffset") String timeOffset, @JsonProperty("uptimeInformation") String uptimeInformation) {
      this.operatingSystemDistribution = operatingSystemDistribution;
      this.operatingSystemVersion = operatingSystemVersion;
      this.javaVersion = javaVersion;
      this.timeZone = timeZone;
      this.timeOffset = timeOffset;
      this.uptimeInformation = uptimeInformation;
   }
}
