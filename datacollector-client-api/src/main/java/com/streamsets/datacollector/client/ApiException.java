package com.streamsets.datacollector.client;

import javax.ws.rs.core.MultivaluedMap;

public class ApiException extends Exception {
   private int code;
   private MultivaluedMap responseHeaders;
   private String responseBody;

   public ApiException() {
      this.code = 0;
      this.responseHeaders = null;
      this.responseBody = null;
   }

   public ApiException(Throwable throwable) {
      super(throwable);
      this.code = 0;
      this.responseHeaders = null;
      this.responseBody = null;
   }

   public ApiException(String message) {
      super(message);
      this.code = 0;
      this.responseHeaders = null;
      this.responseBody = null;
   }

   public ApiException(String message, Throwable throwable, int code, MultivaluedMap responseHeaders, String responseBody) {
      super(message, throwable);
      this.code = 0;
      this.responseHeaders = null;
      this.responseBody = null;
      this.code = code;
      this.responseHeaders = responseHeaders;
      this.responseBody = responseBody;
   }

   public ApiException(String message, int code, MultivaluedMap responseHeaders, String responseBody) {
      this(message, null, code, responseHeaders, responseBody);
   }

   public ApiException(String message, Throwable throwable, int code, MultivaluedMap responseHeaders) {
      this(message, throwable, code, responseHeaders, null);
   }

   public ApiException(int code, MultivaluedMap responseHeaders, String responseBody) {
      this(null, null, code, responseHeaders, responseBody);
   }

   public ApiException(int code, String message) {
      super(message);
      this.code = 0;
      this.responseHeaders = null;
      this.responseBody = null;
      this.code = code;
   }

   public ApiException(int code, String message, MultivaluedMap responseHeaders, String responseBody) {
      this(code, message);
      this.responseHeaders = responseHeaders;
      this.responseBody = responseBody;
   }

   public int getCode() {
      return this.code;
   }

   public MultivaluedMap getResponseHeaders() {
      return this.responseHeaders;
   }

   public String getResponseBody() {
      return this.responseBody;
   }
}
