package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.stage.webclient.common.condition.error.timeout.WebClientConnectTimeoutException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.timeout.WebClientInvokeTimeoutException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.timeout.WebClientRequestTimeoutException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.timeout.WebClientResponseTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public enum TimeoutTypeValues implements Label {
   Default(true, "Default", "Default behavior and fallback configuration"),
   Connect(true, "Connect", "Connect Timeout", WebClientConnectTimeoutException::new),
   Request(true, "Request", "Write Timeout", WebClientRequestTimeoutException::new),
   Response(true, "Response", "Read Timeout", WebClientResponseTimeoutException::new),
   Invoke(true, "Invoke", "Call Timeout", WebClientInvokeTimeoutException::new),
   Stream(false, "Stream", "Streaming Timeout"),
   Others(false, "Others", "Other Transmission Timeouts"),
   Server(false, "Application", "Application Timeout"),
   Blocking(false, "Operation", "Blocking Operation Timeout Exception"),
   Transfer(false, "Transfer", "Network, Socket and Transmission Timeout Exception"),
   Unknown(false, "Unknown", "Unknown Timeout Exception");

   private final boolean eligible;
   private final String label;
   private final String meaning;
   private final Function exception;

   private TimeoutTypeValues(boolean eligible, String label, String meaning) {
      this(eligible, label, meaning, null);
   }

   private TimeoutTypeValues(boolean eligible, String label, String meaning, Function exception) {
      this.eligible = eligible;
      this.label = label;
      this.meaning = meaning;
      this.exception = exception;
   }

   public boolean isEligible() {
      return this.eligible;
   }

   public String getMeaning() {
      return this.meaning;
   }

   public Function getException() {
      return this.exception;
   }

   public String getLabel() {
      return this.label;
   }

   public static TimeoutTypeValues[] eligible() {
      List types = new ArrayList();
      TimeoutTypeValues[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         TimeoutTypeValues type = var1[var3];
         if (type.isEligible()) {
            types.add(type);
         }
      }

      return (TimeoutTypeValues[])types.toArray(new TimeoutTypeValues[0]);
   }

   // $FF: synthetic method
   private static TimeoutTypeValues[] $values() {
      return new TimeoutTypeValues[]{Default, Connect, Request, Response, Invoke, Stream, Others, Server, Blocking, Transfer, Unknown};
   }
}
