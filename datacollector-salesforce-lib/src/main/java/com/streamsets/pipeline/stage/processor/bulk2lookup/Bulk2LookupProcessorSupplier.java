package com.streamsets.pipeline.stage.processor.bulk2lookup;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Job;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobSelector;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobState;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2LookupProcessorEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobRequest;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobResponse;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.LookupAnswer;
import com.streamsets.pipeline.stage.origin.bulkapiv2.Bulk2SourceSupplier;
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

public class Bulk2LookupProcessorSupplier implements Supplier {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2SourceSupplier.class);
   private final Bulk2LookupConfigBean configuration;
   private final Bulk2LookupProcessorEnvironment environment;
   private final Bulk2LookupProcessorCollector collector;
   private final Record record;
   private final CsvParserSettings settings;
   private final int maxBatchSize;

   public Bulk2LookupProcessorSupplier(Bulk2LookupConfigBean configuration, Bulk2LookupProcessorEnvironment environment, Bulk2LookupProcessorCollector collector, Record record, int maxBatchSize) {
      this.configuration = configuration;
      this.environment = environment;
      this.collector = collector;
      this.record = record;
      this.settings = new CsvParserSettings();
      this.settings.setHeaderExtractionEnabled(true);
      this.settings.setMaxColumns(this.configuration.maxColumns);
      this.settings.setMaxCharsPerColumn(1048576);
      this.maxBatchSize = maxBatchSize;
   }

   public String get() {
      LookupAnswer answer = this.recallSingleQuery();
      if (answer == null) {
         JobResponse yieldResponse = this.yieldSingleQuery();
         if (this.collector.isDestroyed()) {
            throw new StageException(this.collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         JobResponse checkResponse = this.checkSingleQuery(yieldResponse);
         if (this.collector.isDestroyed()) {
            throw new StageException(this.collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }

         JobResponse fetchResponse = null;

         do {
            fetchResponse = this.fetchSingleQuery(yieldResponse, checkResponse, fetchResponse == null ? null : fetchResponse.getLocator());
            if (fetchResponse != null) {
               this.batchLocatorQuery(yieldResponse, fetchResponse);
            }
         } while(fetchResponse != null && !fetchResponse.getLocator().equals("null"));
      } else {
         this.collector.getAnswer().getRows().clear();
         this.collector.getAnswer().getRows().addAll(answer.getRows());
      }

      this.cacheSingleQuery();
      this.collector.getAnswer().setDone(true);
      return "ok";
   }

   private JobResponse yieldSingleQuery() {
      try {
         long start = System.currentTimeMillis();
         Operation operation = this.configuration.queryAll ? Operation.QUERY_ALL : Operation.QUERY;
         String query = this.collector.prepareQuery(this.record);
         Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
         LOG.debug("Initial SOQL Single Query to get the offset column is: {}", query);
         JobRequest jobRequest = (new JobRequest(this.environment)).setOperation(operation).setQuery(query).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY);
         Job job = new Job(this.configuration, this.environment, jobRequest);
         JobResponse jobResponse = job.yield();
         long end = System.currentTimeMillis();
         LOG.debug("Single query completed in {} ms", end - start);
         return jobResponse;
      } catch (InterruptedException var11) {
         Thread.currentThread().interrupt();
         throw new StageException(Errors.FORCE_56, new Object[]{var11});
      }
   }

   private JobResponse checkSingleQuery(JobResponse yieldResponse) {
      JobResponse jobResponse;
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
               LOG.debug("Waiting {} milliseconds for single query job {} to complete...", this.configuration.pollInterval, yieldResponse.getId());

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

   private JobResponse fetchSingleQuery(JobResponse yieldResponse, JobResponse checkResponse, String locator) {
      JobResponse jobResponse = null;

      try {
         if (checkResponse.numberRecordsProcessed > 0) {
            LOG.debug("Single query Job {} yielded {} records to process", yieldResponse.getId(), checkResponse.getNumberRecordsProcessed());
            Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
            JobRequest jobRequest = (new JobRequest(this.environment)).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY).setJobId(yieldResponse.getId()).setMaxRecords(this.maxBatchSize).setLocator(locator);
            Job job = new Job(this.configuration, this.environment, jobRequest);
            jobResponse = job.fetch();
         }

         return jobResponse;
      } catch (InterruptedException var8) {
         Thread.currentThread().interrupt();
         throw new StageException(Errors.FORCE_56, new Object[]{var8});
      }
   }

   private String batchLocatorQuery(JobResponse yieldResponse, JobResponse fetchResponse) {
      long processingStart = System.currentTimeMillis();
      LOG.debug("Starting batch processing for single job with id {} and with {} records to process", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
      CsvParser parser = new CsvParser(this.settings);

      InputStreamReader stream;
      long processingEnd;
      long locatorStart;
      long locatorEnd;
      try {
         LOG.debug("Starting response parsing for single job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         processingEnd = System.currentTimeMillis();
         LOG.debug("Starting response streaming for single job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         locatorStart = System.currentTimeMillis();
         stream = new InputStreamReader(IOUtils.toBufferedInputStream(fetchResponse.getInputStream()));
         locatorEnd = System.currentTimeMillis();
         LOG.debug("Finished response streaming for single job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), locatorEnd - locatorStart});
         LOG.debug("Starting response reading for single job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         long readStart = System.currentTimeMillis();
         parser.beginParsing(stream);
         long readEnd = System.currentTimeMillis();
         LOG.debug("Finished response reading for single job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), readEnd - readStart});
         long parserEnd = System.currentTimeMillis();
         LOG.debug("Finished response parsing for single job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), parserEnd - processingEnd});
      } catch (IOException var41) {
         throw new StageException(Errors.FORCE_58, new Object[]{var41});
      } finally {
         try {
            if (fetchResponse.getInputStream() != null) {
               fetchResponse.getInputStream().close();
            }

            fetchResponse.setInputStream(null);
         } catch (Exception var38) {
         }

      }

      try {
         String[] headers;
         try {
            LOG.debug("Starting response headers retrieval for single job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
            locatorStart = System.currentTimeMillis();
            headers = parser.getContext().parsedHeaders();
            locatorEnd = System.currentTimeMillis();
            LOG.debug("Finished response headers retrieval for single job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), locatorEnd - locatorStart});
         } catch (TextParsingException var40) {
            throw new StageException(Errors.FORCE_54, new Object[]{var40.toString(), var40});
         }

         LOG.debug("Starting response batching retrieval for single job with id {} and with {} records to process...", yieldResponse.getId(), fetchResponse.getNumberOfRecords());
         locatorStart = System.currentTimeMillis();

         while(true) {
            String[] fields;
            if ((fields = parser.parseNext()) == null) {
               locatorEnd = System.currentTimeMillis();
               LOG.debug("Finished response batching retrieval for single job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), locatorEnd - locatorStart});
               parser.stopParsing();
               break;
            }

            BatchContext batchContext = this.collector.startBatch();
            BatchMaker batchMaker = batchContext != null ? batchContext.getBatchMaker() : null;
            LinkedHashMap fieldsMap = new LinkedHashMap();

            for(int i = 0; i < headers.length; ++i) {
               fieldsMap.put(headers[i], fields[i]);
            }

            this.collector.addRecord(batchMaker, this.environment.getRecordCreator().addFields(fieldsMap, null));
            this.collector.endBatch(batchContext);
         }
      } finally {
         try {
            if (stream != null) {
               stream.close();
            }

            stream = null;
         } catch (Exception var39) {
         }

      }

      processingEnd = System.currentTimeMillis();
      LOG.debug("Finished batch processing for single job with id {} and with {} records to process... Time spent: {}", new Object[]{yieldResponse.getId(), fetchResponse.getNumberOfRecords(), processingEnd - processingStart});
      return "ok";
   }

   private LookupAnswer recallSingleQuery() {
      return this.configuration.cacheConfig.enabled ? (LookupAnswer)this.environment.getCache().getIfPresent(this.collector.getAnswer().getQuery()) : null;
   }

   private void cacheSingleQuery() {
      if (this.configuration.cacheConfig.enabled) {
         LookupAnswer answer = new LookupAnswer();
         answer.setRows(this.collector.getAnswer().getRows());
         this.environment.getCache().asMap().putIfAbsent(this.collector.getAnswer().getQuery(), answer);
      }

   }
}
