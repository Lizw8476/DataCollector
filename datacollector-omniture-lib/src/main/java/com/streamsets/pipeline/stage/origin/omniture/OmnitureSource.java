package com.streamsets.pipeline.stage.origin.omniture;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.DataParserFormat;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OmnitureSource extends BaseSource {
   private static final int SLEEP_TIME_WAITING_FOR_BATCH_SIZE_MS = 100;
   private static final Logger LOG = LoggerFactory.getLogger(OmnitureSource.class);
   private final String resourceUrl;
   private final String reportDescription;
   private final long requestTimeoutMillis;
   private final CredentialValue username;
   private final CredentialValue sharedSecret;
   private final long maxBatchWaitTime;
   private final int batchSize;
   private final HttpClientMode httpMode;
   private final long pollingInterval;
   private final HttpProxyConfigBean proxySettings;
   private final JsonMapper jsonMapper;
   private ScheduledExecutorService executorService;
   private long recordCount;
   private DataParserFactory parserFactory;
   private ErrorRecordHandler errorRecordHandler;
   private BlockingQueue entityQueue;
   private OmniturePollingConsumer httpConsumer;
   private boolean checkBatchSize = true;

   public OmnitureSource(OmnitureConfig config) {
      this.httpMode = config.getHttpMode();
      this.resourceUrl = config.getResourceUrl();
      this.requestTimeoutMillis = config.getRequestTimeoutMillis();
      this.batchSize = config.getBatchSize();
      this.maxBatchWaitTime = config.getMaxBatchWaitTime();
      this.pollingInterval = config.getPollingInterval();
      this.username = config.getUsername();
      this.sharedSecret = config.getSharedSecret();
      this.reportDescription = config.getReportDescription();
      this.proxySettings = config.getProxySettings();
      this.jsonMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
   }

   private void validateReportDescription(List issues) {
      if (!this.jsonMapper.isValidJson(this.reportDescription)) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REPORT.name(), "reportDescription", Errors.OMNITURE_03, new Object[0]));
      }

   }

   protected List init() {
      List errors = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.entityQueue = new ArrayBlockingQueue(2 * this.batchSize);
      this.parserFactory = ((DataParserFactoryBuilder)((DataParserFactoryBuilder)(new DataParserFactoryBuilder(this.getContext(), DataParserFormat.JSON)).setMode(JsonMode.MULTIPLE_OBJECTS)).setMaxDataLen(-1)).build();
      boolean useProxy = this.proxySettings != null;
      String proxyUsername = null;
      String proxyPassword = null;
      String proxyUri = null;
      if (useProxy) {
         proxyUsername = this.proxySettings.resolveUsername(this.getContext(), "PROXY", "proxySettings.", errors);
         proxyPassword = this.proxySettings.resolvePassword(this.getContext(), "PROXY", "proxySettings.", errors);
         proxyUri = this.proxySettings.proxyUri;
      }

      switch (this.httpMode) {
         case POLLING:
            this.validateReportDescription(errors);
            this.httpConsumer = new OmniturePollingConsumer(this.resourceUrl, this.reportDescription, this.requestTimeoutMillis, this.username, this.sharedSecret, this.entityQueue, useProxy, proxyUri, proxyUsername, proxyPassword);
            this.createPollingConsumer();
            return errors;
         default:
            throw new IllegalStateException("Unrecognized httpMode " + this.httpMode);
      }
   }

   private void createPollingConsumer() {
      this.executorService = new SafeScheduledExecutorService(1, this.getClass().getName());
      LOG.info("Scheduling consumer at polling period {}.", this.pollingInterval);
      this.executorService.scheduleAtFixedRate(this.httpConsumer, 0L, this.pollingInterval, TimeUnit.MILLISECONDS);
   }

   public void destroy() {
      super.destroy();
      switch (this.httpMode) {
         case POLLING:
            if (this.httpConsumer != null) {
               this.httpConsumer.stop();
            }

            if (this.executorService != null) {
               this.executorService.shutdownNow();
            }

            return;
         default:
            throw new IllegalStateException("Unrecognized httpMode " + this.httpMode);
      }
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      long start = System.currentTimeMillis();
      int chunksToFetch = Math.min(this.batchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.batchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.OMNITURE_05, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      while(System.currentTimeMillis() - start < this.maxBatchWaitTime && this.entityQueue.size() < chunksToFetch) {
         try {
            Thread.sleep(100L);
         } catch (InterruptedException var17) {
            break;
         }
      }

      List chunks = new ArrayList(chunksToFetch);
      this.entityQueue.drainTo(chunks, chunksToFetch);
      Iterator var8 = chunks.iterator();

      while(var8.hasNext()) {
         String chunk = (String)var8.next();
         String sourceId = this.getOffset();

         try {
            DataParser parser = this.parserFactory.getParser(sourceId, chunk.getBytes(StandardCharsets.UTF_8));

            try {
               Record record = parser.parse();
               if (record != null) {
                  batchMaker.addRecord(record, new String[0]);
                  ++this.recordCount;
               }
            } catch (Throwable var15) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var14) {
                     var15.addSuppressed(var14);
                  }
               }

               throw var15;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (DataParserException | IOException var16) {
            this.errorRecordHandler.onError(Errors.OMNITURE_00, new Object[]{sourceId, var16.toString(), var16});
         }
      }

      return this.getOffset();
   }

   private String getOffset() {
      return Long.toString(this.recordCount);
   }
}
