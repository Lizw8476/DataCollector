package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.websocket.WebSocketCommon;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.collections.CollectionUtils;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeRequest;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeResponse;

public class PushWebSocketReceiver implements WebSocketReceiver {
   private static final String MAXREQUEST_SYS_PROP = "com.streamsets.websocketspushsource.maxrequest.mb";
   private final WebSocketConfigs webSocketConfigs;
   private int maxRequestSize;
   private final DataParserFormatConfig dataParserFormatConfig;
   private PushSource.Context context;
   private DataParserFactory parserFactory;
   private AtomicLong counter = new AtomicLong();
   private final ResponseConfigBean responseConfig;
   private DataGeneratorFactory dataGeneratorFactory;

   private static int getMaxRequestSizeMBLimit() {
      return Integer.parseInt(System.getProperty("com.streamsets.websocketspushsource.maxrequest.mb", "100"));
   }

   PushWebSocketReceiver(WebSocketConfigs webSocketConfigs, DataParserFormatConfig dataParserFormatConfig, ResponseConfigBean responseConfig) {
      this.webSocketConfigs = webSocketConfigs;
      this.dataParserFormatConfig = dataParserFormatConfig;
      this.responseConfig = responseConfig;
   }

   public PushSource.Context getContext() {
      return this.context;
   }

   public List init(Stage.Context context) {
      this.context = (PushSource.Context)context;
      this.parserFactory = this.dataParserFormatConfig.getParserFactory();
      List issues = new ArrayList();
      int maxRequestSizeMB = this.webSocketConfigs.getMaxRequestSizeMB();
      if (maxRequestSizeMB > getMaxRequestSizeMBLimit()) {
         issues.add(this.getContext().createConfigIssue("HTTP", "maxRequestSizeMB", com.streamsets.pipeline.stage.origin.httpserver.Errors.HTTP_SERVER_PUSH_00, new Object[]{maxRequestSizeMB, getMaxRequestSizeMBLimit()}));
      } else {
         this.maxRequestSize = maxRequestSizeMB * 1000 * 1000;
      }

      this.dataGeneratorFactory = this.responseConfig.dataGeneratorFormatConfig.getDataGeneratorFactory();
      return issues;
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

   }

   public CredentialValue getAppId() {
      return (CredentialValue)this.webSocketConfigs.getAppIds().get(0);
   }

   public boolean isAppIdViaQueryParamAllowed() {
      return this.webSocketConfigs.isAppIdViaQueryParamAllowed();
   }

   public String getUriPath() {
      return "/";
   }

   public boolean validate(ServletUpgradeRequest req, ServletUpgradeResponse res) throws IOException {
      return true;
   }

   public int getIdleTimeout() {
      return this.webSocketConfigs.getIdleTimeout();
   }

   public boolean process(Session session, byte[] payload, int offset, int len) throws IOException {
      String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();

      try {
         DataParser parser = this.parserFactory.getParser(requestId, payload, offset, len);

         boolean var7;
         try {
            var7 = this.process(session, parser);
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

         return var7;
      } catch (DataParserException var11) {
         throw new IOException(var11);
      }
   }

   public boolean process(Session session, String message) throws IOException {
      String requestId = System.currentTimeMillis() + "." + this.counter.getAndIncrement();

      try {
         DataParser parser = this.parserFactory.getParser(requestId, message);

         boolean var5;
         try {
            var5 = this.process(session, parser);
         } catch (Throwable var8) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (parser != null) {
            parser.close();
         }

         return var5;
      } catch (DataParserException var9) {
         throw new IOException(var9);
      }
   }

   private boolean process(Session session, DataParser parser) throws IOException, DataParserException {
      BatchContext batchContext = this.getContext().startBatch();
      List records = new ArrayList();

      for(Record parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
         records.add(parsedRecord);
      }

      Iterator var6 = records.iterator();

      while(var6.hasNext()) {
         Record record = (Record)var6.next();
         batchContext.getBatchMaker().addRecord(record, new String[0]);
      }

      boolean returnValue = this.getContext().processBatch(batchContext);
      List sourceResponseRecords = batchContext.getSourceResponseRecords();
      if (CollectionUtils.isNotEmpty(sourceResponseRecords)) {
         WebSocketCommon.sendOriginResponseToWebSocketClient(session, this.getContext(), this.parserFactory, this.dataGeneratorFactory, sourceResponseRecords, this.responseConfig);
      }

      return returnValue;
   }
}
