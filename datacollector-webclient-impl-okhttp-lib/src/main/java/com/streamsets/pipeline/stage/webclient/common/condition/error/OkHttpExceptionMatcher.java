package com.streamsets.pipeline.stage.webclient.common.condition.error;

import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeoutException;

public class OkHttpExceptionMatcher implements WebClientExceptionMatcher {
   public TimeoutTypeValues match(Throwable throwable) {
      TimeoutTypeValues timeoutType = null;
      if (OkHttpExceptionMatcher.TimeoutType.isConnectTimeout(throwable)) {
         timeoutType = TimeoutTypeValues.Connect;
      } else if (OkHttpExceptionMatcher.TimeoutType.isRequestTimeout(throwable)) {
         timeoutType = TimeoutTypeValues.Request;
      } else if (OkHttpExceptionMatcher.TimeoutType.isResponseTimeout(throwable)) {
         timeoutType = TimeoutTypeValues.Response;
      } else if (OkHttpExceptionMatcher.TimeoutType.isInvokeTimeout(throwable)) {
         timeoutType = TimeoutTypeValues.Invoke;
      } else if (OkHttpExceptionMatcher.TimeoutType.isUnknownTimeout(throwable)) {
         timeoutType = TimeoutTypeValues.Unknown;
      } else {
         timeoutType = TimeoutTypeValues.Others;
      }

      return timeoutType;
   }

   public static enum TimeoutType {
      Connect(TimeoutTypeValues.Connect, new Exception[]{new SocketTimeoutException("Connect timed out"), new ConnectException(), new SocketTimeoutException("Accept timed out"), new UnknownHostException(), new SocketTimeoutException("sent ping but didn't receive pong within")}),
      Request(TimeoutTypeValues.Request, new Exception[]{new SocketTimeoutException("timeout")}),
      Response(TimeoutTypeValues.Response, new Exception[]{new SocketTimeoutException("Read timed out"), new SocketTimeoutException("Receive timed out")}),
      Invoke(TimeoutTypeValues.Invoke, new Exception[]{new InterruptedException(), new InterruptedIOException("timeout"), new InterruptedIOException(), new IOException(), new SocketTimeoutException(), new TimeoutException()}),
      Unknown(TimeoutTypeValues.Unknown);

      private final TimeoutTypeValues type;
      private final List exceptions;

      private TimeoutType(TimeoutTypeValues type) {
         this(type, new Exception[0]);
      }

      private TimeoutType(TimeoutTypeValues type, Exception[] exceptions) {
         this.type = type;
         this.exceptions = Arrays.asList(exceptions);
      }

      public TimeoutTypeValues type() {
         return this.type;
      }

      public List exceptions() {
         return this.exceptions;
      }

      public boolean its(Throwable throwable) {
         Iterator var2 = this.exceptions.iterator();

         Exception exception;
         do {
            do {
               if (!var2.hasNext()) {
                  return false;
               }

               exception = (Exception)var2.next();
            } while(!exception.getClass().equals(throwable.getClass()));
         } while((exception.getMessage() == null || throwable.getMessage() == null || !throwable.getMessage().startsWith(exception.getMessage())) && exception.getMessage() != null);

         return true;
      }

      public static boolean isConnectTimeout(Throwable exception) {
         return Connect.its(exception);
      }

      public static boolean isRequestTimeout(Throwable exception) {
         return Request.its(exception);
      }

      public static boolean isResponseTimeout(Throwable exception) {
         return Response.its(exception);
      }

      public static boolean isInvokeTimeout(Throwable exception) {
         return Invoke.its(exception);
      }

      public static boolean isUnknownTimeout(Throwable exception) {
         return Unknown.its(exception);
      }

      // $FF: synthetic method
      private static TimeoutType[] $values() {
         return new TimeoutType[]{Connect, Request, Response, Invoke, Unknown};
      }
   }
}
