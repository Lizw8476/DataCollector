package com.streamsets.pipeline.stage.origin.eventhubs;

import com.microsoft.azure.eventhubs.EventData;
import com.microsoft.azure.eventprocessorhost.CloseReason;
import com.microsoft.azure.eventprocessorhost.IEventProcessor;
import com.microsoft.azure.eventprocessorhost.PartitionContext;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EventHubProcessor implements IEventProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(EventHubProcessor.class);
   private final PushSource.Context pushSourceContext;
   private final AtomicLong counter;
   private final BlockingQueue errorQueue;
   private final DataParserFactory dataParserFactory;

   EventHubProcessor(PushSource.Context pushSourceContext, DataParserFactory dataParserFactory, BlockingQueue errorQueue, AtomicLong counter) {
      this.pushSourceContext = pushSourceContext;
      this.dataParserFactory = dataParserFactory;
      this.errorQueue = errorQueue;
      this.counter = counter;
   }

   public void onOpen(PartitionContext context) {
      LOG.debug("Partition " + context.getPartitionId() + " is opening");
   }

   public void onClose(PartitionContext context, CloseReason reason) {
      LOG.debug("Partition " + context.getPartitionId() + " is closing for reason " + reason.toString());
   }

   public void onError(PartitionContext context, Throwable error) {
      LOG.error("Partition " + context.getPartitionId() + " onError: " + error.toString());
   }

   public void onEvents(PartitionContext context, Iterable messages) {
      BatchContext batchContext = this.pushSourceContext.startBatch();
      EventData[] lasEventData = new EventData[]{null};
      if (messages != null) {
         messages.forEach((eventData) -> {
            lasEventData[0] = eventData;
            List records = new ArrayList();
            String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();

            try {
               DataParser parser = this.dataParserFactory.getParser(requestId, eventData.getBytes());

               try {
                  for(Record parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
                     records.add(parsedRecord);
                  }

                  Iterator var8 = records.iterator();

                  while(var8.hasNext()) {
                     Record record = (Record)var8.next();
                     batchContext.getBatchMaker().addRecord(record, new String[0]);
                  }
               } catch (Throwable var11) {
                  if (parser != null) {
                     try {
                        parser.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (parser != null) {
                  parser.close();
               }
            } catch (Exception var12) {
               this.errorQueue.offer(var12);
               LOG.warn("Error while processing request payload from: {}", var12.toString(), var12);
            }

         });
      }

      if (this.pushSourceContext.processBatch(batchContext) && lasEventData[0] != null && !this.pushSourceContext.isPreview()) {
         context.checkpoint(lasEventData[0]);
      }

   }
}
