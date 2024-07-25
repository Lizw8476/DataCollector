package com.streamsets.pipeline.stage.origin.websocket;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.websocket.Groups;
import com.streamsets.pipeline.lib.websocket.WebSocketCommon;
import com.streamsets.pipeline.lib.websocket.WebSocketOriginGroups;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.collections.CollectionUtils;
import org.eclipse.jetty.websocket.api.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(MessageProcessor.class);
   private final PushSource.Context context;
   private final int numberOfThreads;
   private final DataFormat dataFormat;
   private final DataParserFormatConfig dataFormatConfig;
   private final ResponseConfigBean responseConfig;
   private final ErrorReporter errorReporter;
   private final AtomicLong counter = new AtomicLong();
   private DataParserFactory dataParserFactory;
   private DataGeneratorFactory dataGeneratorFactory;

   public void init(List issues) {
      this.dataParserFactory = this.createDataParserFactory(issues);
      this.dataGeneratorFactory = this.createDataGeneratorFactory(issues);
   }

   public void destroy() {
      if (this.dataParserFactory != null) {
         this.dataParserFactory.destroy();
      }

   }

   private DataParserFactory createDataParserFactory(List issues) {
      this.dataFormatConfig.stringBuilderPoolSize = this.numberOfThreads;
      this.dataFormatConfig.init(this.context, this.dataFormat, Groups.DATA_FORMAT.name(), "dataFormatConfig", DataFormatConstants.MAX_OVERRUN_LIMIT, issues);
      return this.dataFormatConfig.getParserFactory();
   }

   private DataGeneratorFactory createDataGeneratorFactory(List issues) {
      this.responseConfig.dataGeneratorFormatConfig.init(this.context, this.responseConfig.dataFormat, WebSocketOriginGroups.WEB_SOCKET_RESPONSE.name(), "responseConfig.dataGeneratorFormatConfig", issues);
      return this.responseConfig.dataGeneratorFormatConfig.getDataGeneratorFactory();
   }

   private String getRequestId() {
      return System.currentTimeMillis() + "." + this.counter.getAndIncrement();
   }

   public void processMessage(Session wsSession, String message) {
      this.process(wsSession, () -> {
         return this.dataParserFactory.getParser(this.getRequestId(), message);
      });
   }

   void processBytes(Session wsSession, byte[] payload, int offset, int len) {
      this.process(wsSession, () -> {
         return this.dataParserFactory.getParser(this.getRequestId(), payload, offset, len);
      });
   }

   private void process(Session wsSession, DataParserCreator dataParserCreator) {
      try {
         DataParser parser = dataParserCreator.create();

         try {
            BatchContext batchContext = this.context.startBatch();
            List records = new ArrayList();

            for(Record parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
               records.add(parsedRecord);
            }

            Iterator var7 = records.iterator();

            while(var7.hasNext()) {
               Record record = (Record)var7.next();
               batchContext.getBatchMaker().addRecord(record, new String[0]);
            }

            this.context.processBatch(batchContext);
            List sourceResponseRecords = batchContext.getSourceResponseRecords();
            if (CollectionUtils.isNotEmpty(sourceResponseRecords)) {
               WebSocketCommon.sendOriginResponseToWebSocketClient(wsSession, this.context, this.dataParserFactory, this.dataGeneratorFactory, sourceResponseRecords, this.responseConfig);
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
      } catch (Exception var11) {
         this.errorReporter.report(var11);
         LOG.error("Error while processing request payload from: {}", var11, var11);
      }

   }

   public MessageProcessor(PushSource.Context context, int numberOfThreads, DataFormat dataFormat, DataParserFormatConfig dataFormatConfig, ResponseConfigBean responseConfig, ErrorReporter errorReporter) {
      this.context = context;
      this.numberOfThreads = numberOfThreads;
      this.dataFormat = dataFormat;
      this.dataFormatConfig = dataFormatConfig;
      this.responseConfig = responseConfig;
      this.errorReporter = errorReporter;
   }

   private interface DataParserCreator {
      DataParser create();
   }
}
