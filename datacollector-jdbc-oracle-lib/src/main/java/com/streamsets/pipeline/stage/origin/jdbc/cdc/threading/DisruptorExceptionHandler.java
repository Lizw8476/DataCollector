package com.streamsets.pipeline.stage.origin.jdbc.cdc.threading;

import com.lmax.disruptor.ExceptionHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class DisruptorExceptionHandler extends GenericExceptionHandler implements ExceptionHandler {
   public DisruptorExceptionHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void handleEventException(Throwable throwable, long sequence, Object event) {
      this.handle(throwable);
   }

   public void handleOnStartException(Throwable throwable) {
      this.handle(throwable);
   }

   public void handleOnShutdownException(Throwable throwable) {
      this.handle(throwable);
   }
}
