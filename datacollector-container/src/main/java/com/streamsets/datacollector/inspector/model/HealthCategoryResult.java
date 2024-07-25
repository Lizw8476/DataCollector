package com.streamsets.datacollector.inspector.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.inspector.HealthCategory;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

public class HealthCategoryResult {
   private final HeathCategoryInfo categoryInfo;
   private final List<HealthCheck> healthChecks;

   public HeathCategoryInfo getCategoryInfo() {
      return this.categoryInfo;
   }

   public List<HealthCheck>  getHealthChecks() {
      return this.healthChecks;
   }

   public HealthCategoryResult(HealthCategory category, List<HealthCheck> healthChecks) {
      this.categoryInfo = new HeathCategoryInfo(category);
      this.healthChecks = Collections.unmodifiableList(healthChecks);
   }

   @JsonCreator
   public HealthCategoryResult(@JsonProperty("categoryInfo") HeathCategoryInfo categoryInfo, @JsonProperty("healthChecks") List<HealthCheck> healthChecks) {
      this.categoryInfo = categoryInfo;
      this.healthChecks = healthChecks;
   }

   public static class Builder {
      private final HealthCategory category;
      private final List<HealthCheck.Builder> healthChecks;

      public Builder(HealthCategory category) {
         this.category = category;
         this.healthChecks = new LinkedList();
      }

      public HealthCheck.Builder addHealthCheck(String name, HealthCheck.Severity severity) {
         HealthCheck.Builder builder = new HealthCheck.Builder(name, severity);
         this.healthChecks.add(builder);
         return builder;
      }

      public HealthCategoryResult build() {
         return new HealthCategoryResult(this.category,
                 healthChecks.stream().map(HealthCheck.Builder::build).collect(Collectors.toList()));
      }
   }
}
