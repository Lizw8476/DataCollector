package com.streamsets.pipeline.stage.destination.datalake;

import java.io.IOException;

public class IdleClosedException extends IOException {
   public IdleClosedException() {
   }

   public IdleClosedException(String msg) {
      super(msg);
   }
}
