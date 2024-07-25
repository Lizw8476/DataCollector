package com.streamsets.pipeline.stage.destination.syslog;

import java.io.IOException;

public class CustomIOException extends IOException {
   public CustomIOException(String message, Throwable cause) {
      super(message, cause);
   }
}
