package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import java.util.Map;

public abstract class AbstractCoapServerPushSource<R extends CoapReceiver>
        extends AbstractCoapServerProtoSource<R, PushSource.Context> implements PushSource {
   AbstractCoapServerPushSource(CoapServerConfigs coAPServerConfigs, R receiver) {
      super(coAPServerConfigs, receiver);
   }

   public int getNumberOfThreads() {
      return this.getCoAPServerConfigs().maxConcurrentRequests;
   }

   public void produce(Map map, int i) throws StageException {
      while(!((PushSource.Context)this.getContext()).isStopped()) {
         this.dispatchHttpReceiverErrors(100L);
      }

   }
}
