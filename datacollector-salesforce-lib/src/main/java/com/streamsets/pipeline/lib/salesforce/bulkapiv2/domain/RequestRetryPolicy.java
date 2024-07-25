package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.http.HttpStatus.Code;

public enum RequestRetryPolicy {
   COUNT(10L, Bulk2Constants.REQUEST_RETRIES_WAIT) {
      public boolean reached(RequestRetryControl control) {
         return RequestRetryPolicy.exception(control) || control.count >= this.threshold;
      }
   },
   TIME(Bulk2Constants.REQUEST_RETRIES_TIME, Bulk2Constants.REQUEST_RETRIES_WAIT) {
      public boolean reached(RequestRetryControl control) {
         return RequestRetryPolicy.exception(control) || System.currentTimeMillis() - control.start >= this.threshold;
      }
   };

   static final Map thresholds = (Map)Stream.of((Object)new Object[]{Code.UNAUTHORIZED, 1L}).collect(Collectors.toMap((data) -> {
      return (HttpStatus.Code)data[0];
   }, (data) -> {
      return (Long)data[1];
   }));
   final long threshold;
   final long wait;

   private RequestRetryPolicy(long threshold, long wait) {
      this.threshold = threshold;
      this.wait = wait;
   }

   public abstract boolean reached(RequestRetryControl var1);

   private static boolean exception(RequestRetryControl control) {
      if (control.status == null) {
         return false;
      } else {
         control.counts.put(control.status, (Long)control.counts.getOrDefault(control.status, 0L) + 1L);
         return thresholds.containsKey(control.status) && (Long)control.counts.get(control.status) > (Long)thresholds.get(control.status);
      }
   }

   public long getWait() {
      return this.wait;
   }

   // $FF: synthetic method
   private static RequestRetryPolicy[] $values() {
      return new RequestRetryPolicy[]{COUNT, TIME};
   }

   // $FF: synthetic method
   RequestRetryPolicy(long x2, long x3, Object x4) {
      this(x2, x3);
   }
}
