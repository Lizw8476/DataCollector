package com.streamsets.datacollector.inspector.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.util.ProcessUtil;
import com.streamsets.pipeline.api.impl.Utils;

public class HealthCheck {
   private final String name;
   private final Object value;
   private final Severity severity;
   private final String description;
   private final String details;

   public String getName() {
      return this.name;
   }

   public Object getValue() {
      return this.value;
   }

   public Severity getSeverity() {
      return this.severity;
   }

   public String getDescription() {
      return this.description;
   }

   public String getDetails() {
      return this.details;
   }

   @JsonCreator
   public HealthCheck(@JsonProperty("name") String name, @JsonProperty("value") Object value, @JsonProperty("severity") Severity severity, @JsonProperty("description") String description, @JsonProperty("details") String details) {
      this.name = name;
      this.value = value;
      this.severity = severity;
      this.description = description;
      this.details = details;
   }

   public static enum Severity {
      GREEN,
      YELLOW,
      RED;

      public static Severity smallerIsBetter(long value, long greenToYellow, long yellowToRed) {
         if (value <= greenToYellow) {
            return GREEN;
         } else {
            return value <= yellowToRed ? YELLOW : RED;
         }
      }

      public static Severity higherIsBetter(long value, long greenToYellow, long yellowToRed) {
         if (value >= greenToYellow) {
            return GREEN;
         } else {
            return value >= yellowToRed ? YELLOW : RED;
         }
      }

      public static Severity trueIsBest(boolean value) {
         return value ? GREEN : RED;
      }

      public static Severity falseIsBest(boolean value) {
         return value ? RED : GREEN;
      }

      // $FF: synthetic method
      private static Severity[] $values() {
         return new Severity[]{GREEN, YELLOW, RED};
      }
   }

   public static class Builder {
      private final String name;
      private final Severity severity;
      private Object value;
      private String description;
      private String details;

      public Builder(String name, Severity severity) {
         this.name = name;
         this.severity = severity;
      }

      public Builder withValue(Object value) {
         this.value = value;
         return this;
      }

      public Builder withDescription(String description, Object... args) {
         if (args != null && args.length != 0) {
            this.description = Utils.format(description, args);
         } else {
            this.description = description;
         }

         return this;
      }

      public Builder withDetails(String details) {
         this.details = details;
         return this;
      }

      public Builder withDetails(ProcessUtil.Output output) {
         this.details = Utils.format("success: {}\nstdout: \n{}\nstderr: \n{}\n", new Object[]{output.success, output.stdout, output.stderr});
         return this;
      }

      public HealthCheck build() {
         return new HealthCheck(this.name, this.value, this.severity, this.description, this.details);
      }
   }
}
