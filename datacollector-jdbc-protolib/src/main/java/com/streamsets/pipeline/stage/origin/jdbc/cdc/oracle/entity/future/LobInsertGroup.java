package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.OracleCDCSource;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCConstants;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import org.jetbrains.annotations.Nullable;

class LobInsertGroup extends FutureGroup {
   private final Record insert;
   private final Record update;

   public LobInsertGroup(PotentialInsertGroup potentialInsertGroup, FutureWrapper updateWrapper) throws ExecutionException, InterruptedException, ParsingTimeoutException {
      try {
         this.update = (Record)updateWrapper.getFuture().get(10L, OracleCDCConstants.FUTURE_GET_TIMEOUT_UNIT);
      } catch (TimeoutException var4) {
         throw new ParsingTimeoutException(var4);
      }

      this.futureWrappers = potentialInsertGroup.futureWrappers;
      this.insert = potentialInsertGroup.insert;
      this.futureWrappers.add(updateWrapper);
   }

   boolean isValid() {
      boolean valid = false;
      if (this.insert != null && this.update != null) {
         HashSet insertLobs = new HashSet(OracleCDCSource.splitColumnNames(this.insert.getHeader().getAttribute("internal.lobColumns")));
         HashSet updateLobs = new HashSet(OracleCDCSource.splitColumnNames(this.update.getHeader().getAttribute("internal.lobColumns")));
         if (!insertLobs.isEmpty() && !updateLobs.isEmpty()) {
            Iterator var4 = insertLobs.iterator();

            while(var4.hasNext()) {
               String blobColumnName = (String)var4.next();
               String lobPath = "/" + blobColumnName;
               if (!this.insert.get(lobPath).equals(this.update.get(lobPath))) {
                  valid = true;
                  break;
               }
            }
         }
      }

      return valid;
   }

   public Record getRecord() {
      if (this.insert != null && this.update != null) {
         Set updatePaths = this.update.getEscapedFieldPaths();
         Iterator var2 = updatePaths.iterator();

         while(var2.hasNext()) {
            String path = (String)var2.next();
            this.insert.set(path, this.update.get(path));
         }

         this.insert.getHeader().deleteAttribute("internal.lobColumns");
      }

      return this.insert;
   }

   public @Nullable FutureGroup join(FutureWrapper futureWrapper) {
      return null;
   }
}
