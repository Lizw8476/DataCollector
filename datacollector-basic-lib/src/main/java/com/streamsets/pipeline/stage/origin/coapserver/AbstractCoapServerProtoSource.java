package com.streamsets.pipeline.stage.origin.coapserver;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ProtoSource;
import com.streamsets.pipeline.api.base.BaseStage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public abstract class AbstractCoapServerProtoSource<R extends CoapReceiver, C extends ProtoSource.Context> extends BaseStage<C> {
   private final CoapServerConfigs coAPServerConfigs;
   private R receiver;
   private CoapReceiverServer server;
   private BlockingQueue errorQueue;
   private List errorList;

   AbstractCoapServerProtoSource(CoapServerConfigs coAPServerConfigs, R receiver) {
      this.coAPServerConfigs = coAPServerConfigs;
      this.receiver = receiver;
   }

   protected CoapReceiver getReceiver() {
      return this.receiver;
   }

   CoapServerConfigs getCoAPServerConfigs() {
      return this.coAPServerConfigs;
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.errorQueue = new ArrayBlockingQueue(100);
         this.errorList = new ArrayList(100);
         this.server = new CoapReceiverServer(this.coAPServerConfigs, this.receiver, this.getErrorQueue());
         issues.addAll(this.server.init(this.getContext()));
      }

      return issues;
   }

   public void destroy() {
      if (this.server != null) {
         this.server.destroy();
      }

      super.destroy();
   }

   @VisibleForTesting
   private BlockingQueue getErrorQueue() {
      return this.errorQueue;
   }

   void dispatchHttpReceiverErrors(long intervalMillis) {
      if (intervalMillis > 0L) {
         try {
            Thread.sleep(intervalMillis);
         } catch (InterruptedException var5) {
            ((ProtoSource.Context)this.getContext()).reportError(var5);
         }
      }

      this.errorList.clear();
      this.getErrorQueue().drainTo(this.errorList);
      Iterator var3 = this.errorList.iterator();

      while(var3.hasNext()) {
         Exception exception = (Exception)var3.next();
         ((ProtoSource.Context)this.getContext()).reportError(exception);
      }

   }
}
