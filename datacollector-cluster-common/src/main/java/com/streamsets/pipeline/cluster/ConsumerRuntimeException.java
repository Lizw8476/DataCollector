package com.streamsets.pipeline.cluster;

public class ConsumerRuntimeException extends RuntimeException {
   public ConsumerRuntimeException(String msg, Throwable throwable) {
      super(msg, throwable);
   }
}
