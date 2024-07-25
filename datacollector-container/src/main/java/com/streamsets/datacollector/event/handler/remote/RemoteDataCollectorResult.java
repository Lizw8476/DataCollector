package com.streamsets.datacollector.event.handler.remote;

import java.util.concurrent.Future;

public class RemoteDataCollectorResult {
   private final Future futureAck;
   private final Object immediateResult;
   private final String errorMessage;
   private final boolean error;

   private RemoteDataCollectorResult(Future futureAck, Object immediateResult, boolean error, String errorMessage) {
      this.futureAck = futureAck;
      this.immediateResult = immediateResult;
      this.error = error;
      this.errorMessage = errorMessage;
   }

   public static RemoteDataCollectorResult immediate(Object immediateResult) {
      return new RemoteDataCollectorResult(null, immediateResult, false, null);
   }

   public static RemoteDataCollectorResult futureAck(Future futureResult) {
      return new RemoteDataCollectorResult(futureResult, null, false, null);
   }

   public static RemoteDataCollectorResult error(String errorMessage) {
      return new RemoteDataCollectorResult(null, null, true, errorMessage);
   }

   public static RemoteDataCollectorResult empty() {
      return new RemoteDataCollectorResult(null, null, false, null);
   }

   public Future getFutureAck() {
      return this.futureAck;
   }

   public Object getImmediateResult() {
      return this.immediateResult;
   }

   public String getErrorMessage() {
      return this.errorMessage;
   }

   public boolean isError() {
      return this.error;
   }
}
