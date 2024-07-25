package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan;

import com.streamsets.pipeline.api.Record;
import java.util.Optional;

public class WebClientPlanSpecification {
   private final String endpoint;
   private final Optional record;

   protected WebClientPlanSpecification(WebClientPlanSpecificationBuilder builder) {
      this.endpoint = builder.getEndpoint();
      this.record = builder.getRecord() == null ? Optional.empty() : Optional.of(builder.getRecord());
   }

   public String getEndpoint() {
      return this.endpoint;
   }

   public Optional getRecord() {
      return this.record;
   }

   public static class WebClientPlanSpecificationBuilder {
      private String endpoint;
      private Record record;

      public WebClientPlanSpecification build() {
         return new WebClientPlanSpecification(this);
      }

      public String getEndpoint() {
         return this.endpoint;
      }

      public Record getRecord() {
         return this.record;
      }

      public WebClientPlanSpecificationBuilder withEndpoint(String endpoint) {
         this.endpoint = endpoint;
         return this;
      }

      public WebClientPlanSpecificationBuilder withRecord(Record record) {
         this.record = record;
         return this;
      }
   }
}
