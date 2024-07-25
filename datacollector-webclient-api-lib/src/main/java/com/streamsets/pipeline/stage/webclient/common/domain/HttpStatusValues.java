package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public enum HttpStatusValues implements Label {
   Default(true, HttpStatusGroupValues.Default, 0, "Default", "000 - Default"),
   HTTP_100(false, HttpStatusGroupValues.Informational, 100, "Continue", "100 - Continue"),
   HTTP_101(false, HttpStatusGroupValues.Informational, 101, "Switching Protocols", "101 - Switching Protocols"),
   HTTP_102(false, HttpStatusGroupValues.Informational, 102, "Processing", "102 - Processing"),
   HTTP_103(false, HttpStatusGroupValues.Informational, 103, "Early Hints", "103 - Early Hints"),
   HTTP_200(false, HttpStatusGroupValues.Successful, 200, "OK", "200 - OK"),
   HTTP_201(false, HttpStatusGroupValues.Successful, 201, "Created", "201 - Created"),
   HTTP_202(false, HttpStatusGroupValues.Successful, 202, "Accepted", "202 - Accepted"),
   HTTP_203(true, HttpStatusGroupValues.Successful, 203, "Non Authoritative Information", "203 - Non Authoritative Information"),
   HTTP_204(true, HttpStatusGroupValues.Successful, 204, "No Content", "204 - No Content"),
   HTTP_205(true, HttpStatusGroupValues.Successful, 205, "Reset Content", "205 - Reset Content"),
   HTTP_206(true, HttpStatusGroupValues.Successful, 206, "Partial Content", "206 - Partial Content"),
   HTTP_207(true, HttpStatusGroupValues.Successful, 207, "Multi-Status", "207 - Multi-Status"),
   HTTP_208(true, HttpStatusGroupValues.Successful, 208, "Already Reported (WebDAV)", "208 - Already Reported (WebDAV)"),
   HTTP_226(true, HttpStatusGroupValues.Successful, 226, "IM Used (HTTP Delta Encoding)", "226 - IM Used (HTTP Delta Encoding)"),
   HTTP_300(true, HttpStatusGroupValues.Redirection, 300, "Multiple Choices", "300 - Multiple Choices"),
   HTTP_301(true, HttpStatusGroupValues.Redirection, 301, "Moved Permanently", "301 - Moved Permanently"),
   HTTP_302(true, HttpStatusGroupValues.Redirection, 302, "Found - Moved Temporarily", "302 - Found - Moved Temporarily"),
   HTTP_303(true, HttpStatusGroupValues.Redirection, 303, "See Other", "303 - See Other"),
   HTTP_304(true, HttpStatusGroupValues.Redirection, 304, "Not Modified", "304 - Not Modified"),
   HTTP_305(true, HttpStatusGroupValues.Redirection, 305, "Use Proxy", "305 - Use Proxy"),
   HTTP_306(true, HttpStatusGroupValues.Redirection, 306, "Unused", "306 - Unused"),
   HTTP_307(true, HttpStatusGroupValues.Redirection, 307, "Temporary Redirect", "307 - Temporary Redirect"),
   HTTP_308(true, HttpStatusGroupValues.Redirection, 308, "Permanent Redirect", "308 - Permanent Redirect"),
   HTTP_400(true, HttpStatusGroupValues.ClientError, 400, "Bad Request", "400 - Bad Request"),
   HTTP_401(true, HttpStatusGroupValues.ClientError, 401, "Unauthorized", "401 - Unauthorized"),
   HTTP_402(true, HttpStatusGroupValues.ClientError, 402, "Payment Required (Experimental)", "402 - Payment Required (Experimental)"),
   HTTP_403(true, HttpStatusGroupValues.ClientError, 403, "Forbidden", "403 - Forbidden"),
   HTTP_404(true, HttpStatusGroupValues.ClientError, 404, "Not Found", "404 - Not Found"),
   HTTP_405(true, HttpStatusGroupValues.ClientError, 405, "Method not Allowed", "405 - Method not Allowed"),
   HTTP_406(true, HttpStatusGroupValues.ClientError, 406, "Not Acceptable", "406 - Not Acceptable"),
   HTTP_407(true, HttpStatusGroupValues.ClientError, 407, "Proxy Authentication Required", "407 - Proxy Authentication Required"),
   HTTP_408(true, HttpStatusGroupValues.ClientError, 408, "Request Timeout", "408 - Request Timeout"),
   HTTP_409(true, HttpStatusGroupValues.ClientError, 409, "Conflict", "409 - Conflict"),
   HTTP_410(true, HttpStatusGroupValues.ClientError, 410, "Gone", "410 - Gone"),
   HTTP_411(true, HttpStatusGroupValues.ClientError, 411, "Length Required", "411 - Length Required"),
   HTTP_412(true, HttpStatusGroupValues.ClientError, 412, "Precondition Failed", "412 - Precondition Failed"),
   HTTP_413(true, HttpStatusGroupValues.ClientError, 413, "Payload too Large", "413 - Payload too Large"),
   HTTP_414(true, HttpStatusGroupValues.ClientError, 414, "Request URI too Long", "414 - Request URI Too Long"),
   HTTP_415(true, HttpStatusGroupValues.ClientError, 415, "Unsupported Media Type", "415 - Unsupported Media Type"),
   HTTP_416(true, HttpStatusGroupValues.ClientError, 416, "Request Range Not Satisfiable", "416 - Request Range Not Satisfiable"),
   HTTP_417(true, HttpStatusGroupValues.ClientError, 417, "Expectation Failed", "417 - Expectation Failed"),
   HTTP_418(true, HttpStatusGroupValues.ClientError, 418, "I'm a Teapot", "418 - I'm a Teapot"),
   HTTP_419(true, HttpStatusGroupValues.ClientError, 419, "Insufficient Space on Resource", "419 - Insufficient Space on Resource"),
   HTTP_420(true, HttpStatusGroupValues.ClientError, 420, "Method Failure", "420 - Method Failure"),
   HTTP_421(true, HttpStatusGroupValues.ClientError, 421, "Misdirected Request", "421 - Misdirected Request"),
   HTTP_422(true, HttpStatusGroupValues.ClientError, 422, "Unprocessable Entity - Unprocessable Content (WebDAV)", "422 - Unprocessable Entity - Unprocessable Content (WebDAV)"),
   HTTP_423(true, HttpStatusGroupValues.ClientError, 423, "Locked (WebDAV)", "423 - Locked (WebDAV)"),
   HTTP_424(true, HttpStatusGroupValues.ClientError, 424, "Failed Dependency (WebDAV)", "424 - Failed Dependency (WebDAV)"),
   HTTP_425(true, HttpStatusGroupValues.ClientError, 425, "Too Early (Experimental)", "425 - Too Early (Experimental)"),
   HTTP_426(true, HttpStatusGroupValues.ClientError, 426, "Upgrade Required", "426 - Upgrade Required"),
   HTTP_428(true, HttpStatusGroupValues.ClientError, 428, "Precondition Required", "428 - Precondition Required"),
   HTTP_429(true, HttpStatusGroupValues.ClientError, 429, "Too Many Requests", "429 - Too Many Requests"),
   HTTP_431(true, HttpStatusGroupValues.ClientError, 431, "Request Header Fields Too Large", "431 - Request Header Fields Too Large"),
   HTTP_451(true, HttpStatusGroupValues.ClientError, 451, "Unavailable for Legal Reasons", "451 - Unavailable for Legal Reasons"),
   HTTP_500(true, HttpStatusGroupValues.ServerError, 500, "Internal Server Error", "500 - Internal Server Error"),
   HTTP_501(true, HttpStatusGroupValues.ServerError, 501, "Not Implemented", "501 - Not Implemented"),
   HTTP_502(true, HttpStatusGroupValues.ServerError, 502, "Bad Gateway", "502 - Bad Gateway"),
   HTTP_503(true, HttpStatusGroupValues.ServerError, 503, "Service Unavailable", "503 - Service Unavailable"),
   HTTP_504(true, HttpStatusGroupValues.ServerError, 504, "Gateway Timeout", "504 - Gateway Timeout"),
   HTTP_505(true, HttpStatusGroupValues.ServerError, 505, "HTTP Version not Supported", "505 - HTTP Version not Supported"),
   HTTP_506(true, HttpStatusGroupValues.ServerError, 506, "Variant also Negotiates", "506 - Variant also Negotiates"),
   HTTP_507(true, HttpStatusGroupValues.ServerError, 507, "Insufficient Storage (WebDAV)", "507 - Insufficient Storage (WebDAV)"),
   HTTP_508(true, HttpStatusGroupValues.ServerError, 508, "Loop Detected (WebDAV)", "508 - Loop Detected (WebDAV)"),
   HTTP_510(true, HttpStatusGroupValues.ServerError, 510, "Not Extended", "510 - Not Extended"),
   HTTP_511(true, HttpStatusGroupValues.ServerError, 511, "Network Authentication Required", "511 - Network Authentication Required"),
   Unknown(false, HttpStatusGroupValues.UnknownError, Integer.MAX_VALUE, "Unknown Status", "Max - Unknown Status"),
   Wrong(false, HttpStatusGroupValues.WrongError, Integer.MIN_VALUE, "Wrong Status", "Min- Wrong Status");

   private final boolean eligible;
   private final HttpStatusGroupValues group;
   private final int code;
   private final String message;
   private final String label;
   public static final Map statuses = new HashMap();

   private HttpStatusValues(boolean eligible, HttpStatusGroupValues group, int code, String message, String label) {
      this.eligible = eligible;
      this.group = group;
      this.code = code;
      this.message = message;
      this.label = label;
   }

   public boolean isEligible() {
      return this.eligible;
   }

   public HttpStatusGroupValues getGroup() {
      return this.group;
   }

   public int getCode() {
      return this.code;
   }

   public String getMessage() {
      return this.message;
   }

   public String getLabel() {
      return this.label;
   }

   public static HttpStatusValues[] eligible() {
      List statuses = new ArrayList();
      HttpStatusValues[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         HttpStatusValues status = var1[var3];
         if (status.isEligible()) {
            statuses.add(status);
         }
      }

      return (HttpStatusValues[])statuses.toArray(new HttpStatusValues[0]);
   }

   // $FF: synthetic method
   private static HttpStatusValues[] $values() {
      return new HttpStatusValues[]{Default, HTTP_100, HTTP_101, HTTP_102, HTTP_103, HTTP_200, HTTP_201, HTTP_202, HTTP_203, HTTP_204, HTTP_205, HTTP_206, HTTP_207, HTTP_208, HTTP_226, HTTP_300, HTTP_301, HTTP_302, HTTP_303, HTTP_304, HTTP_305, HTTP_306, HTTP_307, HTTP_308, HTTP_400, HTTP_401, HTTP_402, HTTP_403, HTTP_404, HTTP_405, HTTP_406, HTTP_407, HTTP_408, HTTP_409, HTTP_410, HTTP_411, HTTP_412, HTTP_413, HTTP_414, HTTP_415, HTTP_416, HTTP_417, HTTP_418, HTTP_419, HTTP_420, HTTP_421, HTTP_422, HTTP_423, HTTP_424, HTTP_425, HTTP_426, HTTP_428, HTTP_429, HTTP_431, HTTP_451, HTTP_500, HTTP_501, HTTP_502, HTTP_503, HTTP_504, HTTP_505, HTTP_506, HTTP_507, HTTP_508, HTTP_510, HTTP_511, Unknown, Wrong};
   }

   static {
      HttpStatusValues[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         HttpStatusValues status = var0[var2];
         statuses.put(status.code, status);
      }

   }
}
