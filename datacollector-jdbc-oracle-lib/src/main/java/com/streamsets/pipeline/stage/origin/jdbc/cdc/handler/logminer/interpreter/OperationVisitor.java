package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.interpreter;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserVisitor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserVisitorLarge;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEventHandler;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OperationVisitor {
   private final OracleCDCOriginRealm realm;
   private final MergerEventHandler eventHandler;
   private final ConcurrentLinkedQueue tasks;
   private final ExecutorService executors;
   private final SQLParserVisitor visitor;

   public OperationVisitor(OracleCDCOriginRealm realm) {
      this.realm = realm;
      this.eventHandler = (MergerEventHandler)this.getRealm().getBucketVault().getMergerBucket().getEventHandler();
      this.tasks = new ConcurrentLinkedQueue();
      this.executors = realm.getConfiguration().tuning.parserThreads == 0 ? Executors.newWorkStealingPool() : Executors.newWorkStealingPool(realm.getConfiguration().tuning.parserThreads);
      this.visitor = (SQLParserVisitor)(realm.getConfiguration().data.trackLobs() ? new SQLParserVisitorLarge() : new SQLParserVisitor());
   }

   public void put(Complex complex) {
      CompletableFuture future = CompletableFuture.supplyAsync(new OperationInterpreter(this.realm, this.visitor, complex), this.executors).exceptionally((exception) -> {
         StageException stageException = DataCollectorErrorResolver.getStageException(exception);
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1065, new Object[]{complex, exception});
         }
      });
      complex.setFuture(future);
      this.tasks.offer(complex);
   }

   public Complex get() {
      Complex complex = null;

      while(this.alive() && complex == null) {
         complex = (Complex)this.tasks.poll();
         if (complex == null) {
            try {
               Thread.sleep(10L);
            } catch (InterruptedException var3) {
               this.executors.shutdownNow();
               Thread.currentThread().interrupt();
               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1064, new Object[]{var3});
            }
         }
      }

      return complex;
   }

   public boolean alive() {
      return this.getEventHandler().getSourceDisruptor().isActive() && this.getEventHandler().getTargetDisruptor().isActive() && this.getRealm().isActive() && this.getRealm().isProducing();
   }

   public void shutdown() {
      try {
         this.executors.shutdownNow();
      } catch (Throwable var2) {
      }

   }

   private OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   private MergerEventHandler getEventHandler() {
      return this.eventHandler;
   }
}
