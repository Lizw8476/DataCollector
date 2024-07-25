package com.streamsets.pipeline.stage.origin.tcp.flumeavroipc;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.origin.tcp.Errors;
import com.streamsets.pipeline.stage.origin.tcp.StopPipelineHandler;
import java.io.IOException;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.flume.source.avro.AvroFlumeEvent;
import org.apache.flume.source.avro.AvroSourceProtocol;
import org.apache.flume.source.avro.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SDCFlumeAvroIpcProtocolHandler implements AvroSourceProtocol {
   private static final Logger LOG = LoggerFactory.getLogger(SDCFlumeAvroIpcProtocolHandler.class);
   private final PushSource.Context context;
   private final DataParserFactory parserFactory;
   private final StopPipelineHandler stopPipelineHandler;
   private AtomicLong errorRecordCount;

   public SDCFlumeAvroIpcProtocolHandler(PushSource.Context context, DataParserFactory parserFactory, StopPipelineHandler stopPipelineHandler) {
      this.context = context;
      this.parserFactory = parserFactory;
      this.stopPipelineHandler = stopPipelineHandler;
   }

   public Status append(AvroFlumeEvent avroEvent) {
      return this.parseRecordsInSingleBatch(Collections.singletonList(avroEvent));
   }

   public Status appendBatch(List events) {
      return this.parseRecordsInSingleBatch(events);
   }

   private Status parseRecordsInSingleBatch(List events) {
      Status returnStatus = Status.OK;
      BatchContext batchContext = this.context.startBatch();
      Iterator var4 = events.iterator();

      while(var4.hasNext()) {
         AvroFlumeEvent event = (AvroFlumeEvent)var4.next();

         try {
            DataParser parser = this.parserFactory.getParser(String.format("SDCAvroSource_%s", this.context.getStageInfo().getInstanceName()), event.getBody().array());

            try {
               for(Record record = parser.parse(); record != null; record = parser.parse()) {
                  batchContext.getBatchMaker().addRecord(record, new String[0]);
               }
            } catch (Throwable var10) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (IOException | DataParserException var11) {
            switch (this.context.getOnErrorRecord()) {
               case DISCARD:
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Discarding error record due to exception as per stage configuration: {}", var11.getMessage(), var11);
                  }
                  break;
               case STOP_PIPELINE:
                  LOG.error("Stopping pipeline due to error record as per stage configuration: {}", var11.getMessage(), var11);
                  StageException failException = null;
                  if (var11 instanceof IOException) {
                     failException = new StageException(Errors.TCP_301, new Object[]{var11.getMessage(), var11});
                  } else if (var11 instanceof DataParserException) {
                     failException = (DataParserException)var11;
                  }

                  this.stopPipelineHandler.stopPipeline(this.context.getPipelineId(), (StageException)failException);
                  returnStatus = Status.FAILED;
                  break;
               case TO_ERROR:
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Sending error record to error stream due to exception as per stage configuration: {}", var11.getMessage(), var11);
                  }

                  Record errorRecord = this.context.createRecord(String.format("SDCAvroSource_error_%d", this.errorRecordCount.getAndIncrement()));
                  batchContext.toError(errorRecord, var11);
            }
         }
      }

      this.context.processBatch(batchContext);
      return returnStatus;
   }
}
