package com.streamsets.pipeline.stage.origin.restservice;

import java.util.List;

public class ResponseEnvelope {
   private int httpStatusCode;
   private List data;
   private List error;
   private String errorMessage;

   public int getHttpStatusCode() {
      return this.httpStatusCode;
   }

   public void setHttpStatusCode(int httpStatusCode) {
      this.httpStatusCode = httpStatusCode;
   }

   public List getData() {
      return this.data;
   }

   public void setData(List data) {
      this.data = data;
   }

   public List getError() {
      return this.error;
   }

   public void setError(List error) {
      this.error = error;
   }

   public String getErrorMessage() {
      return this.errorMessage;
   }

   public void setErrorMessage(String errorMessage) {
      this.errorMessage = errorMessage;
   }
}
