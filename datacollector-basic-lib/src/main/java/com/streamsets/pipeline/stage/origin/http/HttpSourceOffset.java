package com.streamsets.pipeline.stage.origin.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class HttpSourceOffset {
   private static final Logger LOG = LoggerFactory.getLogger(HttpSourceOffset.class);
   private String url;
   private String parameterHash;
   private long time;
   private int startAt;

   HttpSourceOffset(String url, String parameterHash, long time, int startAt) {
      this.url = url;
      this.parameterHash = parameterHash;
      this.time = time;
      this.startAt = startAt;
   }

   String getUrl() {
      return this.url;
   }

   String getParameterHash() {
      return this.parameterHash;
   }

   long getTime() {
      return this.time;
   }

   int getStartAt() {
      return this.startAt;
   }

   public String toString() {
      return "url::" + this.url + "::params::" + this.parameterHash + "::time::" + this.time + "::startAt::" + this.startAt;
   }

   static HttpSourceOffset fromString(String s) {
      LOG.debug("Parsing HttpSourceOffset from '{}'", s);
      String[] parts = s.split("::");
      if (parts.length < 8) {
         throw new IllegalArgumentException("Offset must have at least 8 parts");
      } else {
         return new HttpSourceOffset(parts[1], parts[3], Long.parseLong(parts[5]), Integer.parseInt(parts[7]));
      }
   }

   public void incrementStartAt(int i) {
      this.startAt += i;
   }
}
