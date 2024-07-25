package com.streamsets.pipeline.cluster;

public class ProducerRuntimeException extends RuntimeException {
   public ProducerRuntimeException(String msg, Throwable throwable) {
      super(msg, throwable);
   }
}
