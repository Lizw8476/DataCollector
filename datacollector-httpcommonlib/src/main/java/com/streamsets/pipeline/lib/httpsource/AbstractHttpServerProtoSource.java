package com.streamsets.pipeline.lib.httpsource;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ProtoSource;
import com.streamsets.pipeline.api.base.BaseStage;
import com.streamsets.pipeline.lib.http.AbstractHttpReceiverServer;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiver;
import com.streamsets.pipeline.lib.http.HttpReceiverServer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public abstract class AbstractHttpServerProtoSource<R extends HttpReceiver, C extends ProtoSource.Context>
        extends BaseStage<C> {
   private final HttpConfigs httpConfigs;
   private R receiver;
   protected AbstractHttpReceiverServer server;
   private BlockingQueue errorQueue;
   private List errorList;

   public AbstractHttpServerProtoSource(HttpConfigs httpConfigs, R receiver) {
      this.httpConfigs = httpConfigs;
      this.receiver = receiver;
   }

   protected R getReceiver() {
      return this.receiver;
   }

   public HttpConfigs getHttpConfigs() {
      return this.httpConfigs;
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.errorQueue = new ArrayBlockingQueue(100);
         this.errorList = new ArrayList(100);
         this.server = this.getHttpReceiver();
         issues.addAll(this.server.init(this.getContext()));
      }

      return issues;
   }

   protected AbstractHttpReceiverServer getHttpReceiver() {
      return new HttpReceiverServer(this.httpConfigs, this.receiver, this.getErrorQueue());
   }

   public void destroy() {
      if (this.server != null) {
         this.server.destroy();
      }

      if (this.receiver != null) {
         this.receiver.destroy();
      }

      super.destroy();
   }

   @VisibleForTesting
   protected BlockingQueue getErrorQueue() {
      return this.errorQueue;
   }

   protected void dispatchHttpReceiverErrors(long intervalMillis) {
      if (intervalMillis > 0L) {
         try {
            Thread.sleep(intervalMillis);
         } catch (InterruptedException var5) {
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
