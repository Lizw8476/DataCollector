package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.jetbrains.annotations.Nullable;

class PotentialInsertGroup extends FutureGroup {
   final Record insert;
   private OracleCDCConfigBean configBean;

   public PotentialInsertGroup(FutureWrapper insertFuture, OracleCDCConfigBean configBean) throws ExecutionException, InterruptedException, ParsingTimeoutException {
      try {
         this.insert = (Record)insertFuture.getFuture().get(10L, OracleCDCConstants.FUTURE_GET_TIMEOUT_UNIT);
      } catch (TimeoutException var4) {
         throw new ParsingTimeoutException(var4);
      }

      this.futureWrappers.add(insertFuture);
      this.configBean = configBean;
   }

   public Record getRecord() {
      if (this.insert != null && this.insert.getHeader().getAttributeNames().contains("internal.lobColumns")) {
         this.insert.getHeader().deleteAttribute("internal.lobColumns");
      }

      return this.insert;
   }

   public @Nullable FutureGroup join(FutureWrapper futureWrapper) throws ExecutionException, InterruptedException, ParsingTimeoutException {
      if (this.insert != null && futureWrapper.getOpCode() == OracleCDCOperation.UPDATE.getCode() && this.configBean.lobsEnabled) {
         LobInsertGroup lobInsertGroup = new LobInsertGroup(this, futureWrapper);
         if (lobInsertGroup.isValid()) {
            return lobInsertGroup;
         }
      }

      return null;
   }
}
