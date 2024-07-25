package com.streamsets.pipeline.stage.origin.bulkapiv2;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Bulk2Collector;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Job;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobSelector;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobState;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2SourceEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobRequest;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobResponse;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.SliceStatus;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset.Bulk2SourceOffsetSlice;
import com.univocity.parsers.common.TextParsingException;
import com.univocity.parsers.csv.CsvParser;
import com.univocity.parsers.csv.CsvParserSettings;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2SourceSupplier implements Supplier {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2SourceSupplier.class);
   private final Bulk2SourceConfigBean configuration;
   private final Bulk2SourceEnvironment environment;
   private final Bulk2Collector collector;
   private final CsvParserSettings settings;
   private final Bulk2SourceOffsetSlice slice;
   private final int maxBatchSize;

   public Bulk2SourceSupplier(Bulk2SourceConfigBean configuration, Bulk2SourceEnvironment environment, Bulk2Collector collector, Bulk2SourceOffsetSlice slice, int maxBatchSize) {
      this.configuration = configuration;
      this.environment = environment;
      this.collector = collector;
      this.settings = new CsvParserSettings();
      this.settings.setHeaderExtractionEnabled(true);
      this.settings.setMaxColumns(this.configuration.maxColumns);
      this.settings.setMaxCharsPerColumn(1048576);
      this.slice = slice;
      this.maxBatchSize = maxBatchSize;
   }

   public String get() {
      String var5;
      try {
         this.setThreadName(SliceStatus.YIELD);
         JobResponse yieldResponse = this.yieldPartitionQuery();
         if (this.collector.isDestroyed()) {
            throw new StageException(this.collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         this.setThreadName(SliceStatus.CHECK);
         JobResponse checkResponse = this.checkPartitionQuery(yieldResponse);
         if (this.collector.isDestroyed()) {
            throw new StageException(this.collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         this.setThreadName(SliceStatus.FETCH);
         JobResponse fetchResponse = this.fetchPartitionQuery(yieldResponse, checkResponse);
         if (this.collector.isDestroyed()) {
            throw new StageException(this.collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         String offset = null;
         if (checkResponse.numberRecordsProcessed > 0) {
            this.setThreadName(SliceStatus.BATCH);
            offset = this.batchPartitionQuery(yieldResponse, fetchResponse);
         }

         var5 = offset;
      } finally {
         this.setThreadName(SliceStatus.ENDED);
      }

      return var5;
   }

   private JobResponse yieldPartitionQuery() {
      JobResponse jobResponse = null;

      try {
         long start = System.currentTimeMillis();
         Operation operation = this.configuration.queryAll ? Operation.QUERY_ALL : Operation.QUERY;
         String query = this.collector.preparePartitionQuery(this.slice.getCommitOffset() != null ? this.slice.getCommitOffset() : this.slice.getInitialOffset(), this.slice.getFinalOffset(), this.slice.getCommitOffset() != null);
         Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
         LOG.debug("Partial SOQL Partial Query to generate the rows is: {}", query);
         JobRequest jobRequest = (new JobRequest(this.environment)).setOperation(operation).setQuery(query).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY);
         Job job = new Job(this.configuration, this.environment, jobRequest);
         jobResponse = job.yield();
         long end = System.currentTimeMillis();
         LOG.debug("Partial query completed in {} ms", end - start);
         return jobResponse;
      } catch (InterruptedException var11) {
         Thread.currentThread().interrupt();
         throw new StageException(Errors.FORCE_56, new Object[]{var11});
      }
   }

   private JobResponse checkPartitionQuery(JobResponse yieldResponse) {
      JobResponse jobResponse = null;

      do {
         if (this.collector.isDestroyed()) {
            throw new StageException(this.collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         try {
            Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
            JobRequest jobRequest = (new JobRequest(this.environment)).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY).setJobId(yieldResponse.getId());
            Job job = new Job(this.configuration, this.environment, jobRequest);
            jobResponse = job.check();
            if (jobResponse.state.isFinished()) {
               if (jobResponse.state != JobState.JobComplete) {
                  throw new StageException(Errors.FORCE_52, new Object[]{jobResponse.state.toString(), jobResponse.erroCode, jobResponse.message});
               }
            } else {
               LOG.debug("Waiting {} milliseconds for partial job {} to complete...", this.configuration.pollInterval, yieldResponse.getId());

               try {
                  Thread.sleep((long)this.configuration.pollInterval);
               } catch (InterruptedException var7) {
                  throw new StageException(Errors.FORCE_56, new Object[0]);
               }
            }
         } catch (InterruptedException var8) {
            Thread.currentThread().interrupt();
            throw new StageException(Errors.FORCE_56, new Object[]{var8});
         }
      } while(jobResponse.state.isRunning());

      return jobResponse;
   }

   private JobResponse fetchPartitionQuery(JobResponse yieldResponse, JobResponse checkResponse) {
      JobResponse jobResponse = null;

      try {
         if (checkResponse.numberRecordsProcessed > 0) {
            LOG.debug("Partial job {} yielded {} records to process", yieldResponse.getId(), checkResponse.numberRecordsProcessed);
            Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
            JobRequest jobRequest = (new JobRequest(this.environment)).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY).setJobId(yieldResponse.getId());
            Job job = new Job(this.configuration, this.environment, jobRequest);
            jobResponse = job.fetch();
         } else {
            LOG.debug("Partial job {} yielded no records to process", yieldResponse.getId());
         }

         return jobResponse;
      } catch (InterruptedException var7) {
         Thread.currentThread().interrupt();
         throw new StageException(Errors.FORCE_56, new Object[]{var7});
      }
   }

   private String batchPartitionQuery(JobResponse yieldResponse, JobResponse fetchResponse) {
      long processingStart = System.currentTimeMillis();
      LOG.debug("Starting batch processing for partial job with id {} and with {} records to process", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
      String offset = null;
      CsvParser parser = new CsvParser(this.settings);
      InputStreamReader stream = null;

      long processingEnd;
      long partitionStart;
      long headersEnd;
      try {
         LOG.debug("Starting response parsing for partial job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         processingEnd = System.currentTimeMillis();
         LOG.debug("Starting response streaming for partial job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         partitionStart = System.currentTimeMillis();
         stream = new InputStreamReader(IOUtils.toBufferedInputStream(fetchResponse.getInputStream()));
         headersEnd = System.currentTimeMillis();
         LOG.debug("Finished response streaming for partial job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), headersEnd - partitionStart});
         LOG.debug("Starting response reading for partial job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         long readStart = System.currentTimeMillis();
         parser.beginParsing(stream);
         long readEnd = System.currentTimeMillis();
         LOG.debug("Finished response reading for partial job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), readEnd - readStart});
         long parserEnd = System.currentTimeMillis();
         LOG.debug("Finished response parsing for partial job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), parserEnd - processingEnd});
      } catch (IOException var46) {
         throw new StageException(Errors.FORCE_58, new Object[]{var46});
      } finally {
         try {
            if (fetchResponse.getInputStream() != null) {
               fetchResponse.getInputStream().close();
            }

            fetchResponse.setInputStream(null);
         } catch (Exception var43) {
         }

      }

      try {
         String[] fields = null;

         String[] headers;
         try {
            LOG.debug("Starting response headers retrieval for partial job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
            partitionStart = System.currentTimeMillis();
            headers = parser.getContext().parsedHeaders();
            this.slice.headers = headers;
            headersEnd = System.currentTimeMillis();
            LOG.debug("Finished response headers retrieval for partial job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), headersEnd - partitionStart});
         } catch (TextParsingException var45) {
            throw new StageException(Errors.FORCE_54, new Object[]{var45.toString(), var45});
         }

         LOG.debug("Starting response batching retrieval for partial job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         partitionStart = System.currentTimeMillis();
         offset = null;
         this.slice.currentOffset = offset;
         int threadSize = 0;
         this.slice.threadSize = threadSize;

         label299:
         while(true) {
            LOG.debug("Starting response batching iteration for partial job with id {} and with {} records to process... Offset at: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), offset});
            long partitionEnd = System.currentTimeMillis();
            long batchEdge = partitionEnd + (long)this.configuration.basicConfig.maxWaitTime;
            BatchContext batchContext = this.collector.startBatch();
            BatchMaker batchMaker = batchContext != null ? batchContext.getBatchMaker() : null;
            int batchSize = 0;
            this.slice.batchSize = batchSize;

            while(true) {
               if (threadSize >= -1) {
               }

               if (batchSize >= this.maxBatchSize || System.currentTimeMillis() >= batchEdge || (fields = parser.parseNext()) == null) {
                  long batchEnd = System.currentTimeMillis();
                  LOG.debug("Finished response batching iteration for partial job with id {} and with {} records to process... Offset at: {}. Thread size: {}. Batch size: {}. Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), offset, threadSize, batchSize, batchEnd - partitionEnd});
                  LOG.debug("Starting response batching iteration processing for partial job with id {} and with {} records to process... Offset at: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), offset});
                  long flushStart = System.currentTimeMillis();
                  this.collector.endBatch(batchContext);
                  long flushEnd = System.currentTimeMillis();
                  LOG.debug("Finished response batching iteration processing for partial job with id {} and with {} records to process... Offset at: {}. Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), offset, flushEnd - flushStart});
                  this.slice.setCommitOffset(offset);
                  this.environment.getEventsManager().records.addAndGet((long)batchSize);
                  if (fields == null) {
                     partitionEnd = System.currentTimeMillis();
                     LOG.debug("Finished response batching retrieval for partial job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), partitionEnd - partitionStart});
                     parser.stopParsing();
                     this.slice.setDone(true);
                     break label299;
                  }

                  if (threadSize >= -1) {
                  }
                  break;
               }

               this.slice.fields = fields;
               LinkedHashMap fieldsMap = new LinkedHashMap();

               for(int i = 0; i < headers.length; ++i) {
                  fieldsMap.put(headers[i], fields[i]);
               }

               offset = this.collector.addRecord(batchMaker, this.environment.getRecordCreator().addFields(fieldsMap, null));
               this.slice.currentOffset = offset;
               ++batchSize;
               ++threadSize;
               this.slice.threadSize = threadSize;
               this.slice.batchSize = batchSize;
            }
         }
      } finally {
         try {
            if (stream != null) {
               stream.close();
            }

            stream = null;
         } catch (Exception var44) {
         }

      }

      processingEnd = System.currentTimeMillis();
      LOG.debug("Finished batch processing for partial job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), processingEnd - processingStart});
      return offset;
   }

   private void setThreadName(SliceStatus status) {
      Thread.currentThread().setName(this.slice.threadName + " - " + status.getStatus());
   }
}
