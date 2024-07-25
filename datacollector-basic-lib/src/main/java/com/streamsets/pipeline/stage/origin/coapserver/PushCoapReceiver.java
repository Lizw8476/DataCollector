package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class PushCoapReceiver implements CoapReceiver {
   private static final String MAXREQUEST_SYS_PROP = "com.streamsets.coappushsource.maxrequest.mb";
   private final CoapServerConfigs coAPServerConfigs;
   private final DataParserFormatConfig dataParserFormatConfig;
   private PushSource.Context context;
   private DataParserFactory parserFactory;
   private AtomicLong counter = new AtomicLong();

   private static int getMaxRequestSizeMBLimit() {
      return Integer.parseInt(System.getProperty("com.streamsets.coappushsource.maxrequest.mb", "100"));
   }

   PushCoapReceiver(CoapServerConfigs coAPServerConfigs, DataParserFormatConfig dataParserFormatConfig) {
      this.coAPServerConfigs = coAPServerConfigs;
      this.dataParserFormatConfig = dataParserFormatConfig;
   }

   public PushSource.Context getContext() {
      return this.context;
   }

   public List init(Stage.Context context) {
      this.context = (PushSource.Context)context;
      this.parserFactory = this.dataParserFormatConfig.getParserFactory();
      List issues = new ArrayList();
      return issues;
   }

   public String getResourceName() {
      try {
         return this.coAPServerConfigs.resourceName.get();
      } catch (StageException var2) {
         throw new RuntimeException("Can't resolve resource name", var2);
      }
   }

   public boolean process(byte[] payload) throws IOException {
      String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();

      try {
         DataParser parser = this.parserFactory.getParser(requestId, payload);

         boolean var4;
         try {
            var4 = this.process(parser);
         } catch (Throwable var7) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (parser != null) {
            parser.close();
         }

         return var4;
      } catch (DataParserException var8) {
         throw new IOException(var8);
      }
   }

   private boolean process(DataParser parser) throws IOException, DataParserException {
      BatchContext batchContext = this.getContext().startBatch();
      List records = new ArrayList();

      for(Record parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
         records.add(parsedRecord);
      }

      Iterator var5 = records.iterator();

      while(var5.hasNext()) {
         Record record = (Record)var5.next();
         batchContext.getBatchMaker().addRecord(record, new String[0]);
      }

      return this.getContext().processBatch(batchContext);
   }
}
