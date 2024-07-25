package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.jetbrains.annotations.Nullable;

class SingleFuture extends FutureWrapper implements FutureItem {
   public SingleFuture(FutureWrapper futureWrapper) {
      super(futureWrapper.getFuture(), futureWrapper.getSql(), futureWrapper.getSequence(), futureWrapper.getOpCode());
   }

   public boolean isGroup() {
      return false;
   }

   public Record getRecord() throws ExecutionException, InterruptedException, ParsingTimeoutException {
      Record record;
      try {
         record = (Record)this.getFuture().get(10L, OracleCDCConstants.FUTURE_GET_TIMEOUT_UNIT);
      } catch (TimeoutException var3) {
         throw new ParsingTimeoutException(var3);
      }

      if (record != null && this.getOpCode() == OracleCDCOperation.UPDATE.getCode()) {
         record.getHeader().deleteAttribute("internal.lobColumns");
      }

      return record;
   }

   public @Nullable FutureGroup join(FutureWrapper other) throws ExecutionException, InterruptedException {
      return null;
   }
}
