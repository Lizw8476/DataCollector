package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task;

import java.util.Optional;

public class WebClientTaskSpecification {
   private final String endpoint;
   private final String method;
   private final Optional body;
   private final Optional contentType;
   private final Optional inputRecord;

   protected WebClientTaskSpecification(WebClientTaskSpecificationBuilder builder) {
      this.endpoint = builder.getEndpoint();
      this.method = builder.getMethod();
      this.body = builder.getBody();
      this.contentType = builder.getContentType();
      this.inputRecord = builder.getInputRecord();
   }

   public String getEndpoint() {
      return this.endpoint;
   }

   public String getMethod() {
      return this.method;
   }

   public Optional getBody() {
      return this.body;
   }

   public Optional getContentType() {
      return this.contentType;
   }

   public Optional getInputRecord() {
      return this.inputRecord;
   }

   public static class WebClientTaskSpecificationBuilder {
      private String endpoint;
      private String method;
      private Optional body;
      private Optional contentType;
      private Optional inputRecord;

      public WebClientTaskSpecification build() {
         return new WebClientTaskSpecification(this);
      }

      public String getEndpoint() {
         return this.endpoint;
      }

      public String getMethod() {
         return this.method;
      }

      public Optional getBody() {
         return this.body;
      }

      public Optional getContentType() {
         return this.contentType;
      }

      public Optional getInputRecord() {
         return this.inputRecord;
      }

      public WebClientTaskSpecificationBuilder withEndpoint(String endpoint) {
         this.endpoint = endpoint;
         return this;
      }

      public WebClientTaskSpecificationBuilder withMethod(String method) {
         this.method = method;
         return this;
      }

      public WebClientTaskSpecificationBuilder withBody(Optional body) {
         this.body = body;
         return this;
      }

      public WebClientTaskSpecificationBuilder withContentType(Optional contentType) {
         this.contentType = contentType;
         return this;
      }

      public WebClientTaskSpecificationBuilder withInputRecord(Optional inputRecord) {
         this.inputRecord = inputRecord;
         return this;
      }
   }
}
