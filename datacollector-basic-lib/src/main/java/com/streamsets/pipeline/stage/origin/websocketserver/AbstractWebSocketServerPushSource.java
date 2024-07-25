package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractWebSocketServerPushSource<R extends WebSocketReceiver> extends AbstractWebSocketServerProtoSource<R, PushSource.Context> implements PushSource {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractWebSocketServerPushSource.class);

   public AbstractWebSocketServerPushSource(HttpConfigs httpConfigs, R receiver) {
      super(httpConfigs, receiver);
   }

   public int getNumberOfThreads() {
      return this.getHttpConfigs().getMaxConcurrentRequests();
   }

   public void produce(Map map, int i) throws StageException {
      try {
         this.server.startServer();

         while(!(this.getContext()).isStopped()) {
            this.dispatchHttpReceiverErrors(100L);
         }
      } finally {
         LOG.trace("Destroying server");
         this.server.destroy();
      }

   }
}
