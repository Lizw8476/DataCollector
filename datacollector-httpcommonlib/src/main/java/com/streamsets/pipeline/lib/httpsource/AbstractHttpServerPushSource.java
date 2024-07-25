package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiver;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractHttpServerPushSource<R extends HttpReceiver>
        extends AbstractHttpServerProtoSource<R, PushSource.Context> implements PushSource {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractHttpServerPushSource.class);

   public AbstractHttpServerPushSource(HttpConfigs httpConfigs, R receiver) {
      super(httpConfigs, receiver);
   }

   public int getNumberOfThreads() {
      return this.getHttpConfigs().getMaxConcurrentRequests();
   }

   public void produce(Map map, int i) throws StageException {
      try {
         String serverUrl = this.server.startServer();
         this.onServerStart(serverUrl);

         while(!((PushSource.Context)this.getContext()).isStopped()) {
            this.dispatchHttpReceiverErrors(100L);
         }
      } finally {
         LOG.trace("Destroying server");
         this.server.destroy();
      }

   }

   protected void onServerStart(String serverUrl) {
   }
}
