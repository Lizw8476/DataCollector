package com.streamsets.pipeline.lib.httpsource;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiver;

public abstract class AbstractHttpServerSource<R extends HttpReceiver>
        extends AbstractHttpServerProtoSource<R, Source.Context> implements Source, OffsetCommitter {
   private long counter;

   public AbstractHttpServerSource(HttpConfigs httpConfigs, R receiver) {
      super(httpConfigs, receiver);
   }

   protected long getProduceSleepMillis() {
      return 1000L;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      this.dispatchHttpReceiverErrors(this.getProduceSleepMillis());
      return "::abstracthttpserversource::" + this.counter++ + System.currentTimeMillis();
   }

   public void commit(String offset) throws StageException {
   }
}
