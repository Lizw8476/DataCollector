package com.streamsets.pipeline.stage.origin.kinesis;

import com.amazonaws.services.kinesis.clientlibrary.interfaces.v2.IRecordProcessor;
import com.amazonaws.services.kinesis.clientlibrary.interfaces.v2.IRecordProcessorFactory;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.util.concurrent.BlockingQueue;

public class StreamSetsRecordProcessorFactory implements IRecordProcessorFactory {
   private final PushSource.Context context;
   private final DataParserFactory parserFactory;
   private final int maxBatchSize;
   private final BlockingQueue error;
   private final int throttleWaitTime;
   private final int throttleMaxRetries;

   StreamSetsRecordProcessorFactory(PushSource.Context context, DataParserFactory parserFactory, int maxBatchSize, BlockingQueue error, int throttleWaitTime, int throttleMaxRetries) {
      this.context = context;
      this.parserFactory = parserFactory;
      this.maxBatchSize = maxBatchSize;
      this.error = error;
      this.throttleWaitTime = throttleWaitTime;
      this.throttleMaxRetries = throttleMaxRetries;
   }

   public IRecordProcessor createProcessor() {
      return new StreamSetsRecordProcessor(this.context, this.parserFactory, this.maxBatchSize, this.error, this.throttleWaitTime, this.throttleMaxRetries);
   }
}
