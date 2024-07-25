package com.streamsets.pipeline.stage.origin.bulkapiv2;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Bulk2Collector;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Job;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobSelector;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.JobState;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.Operation;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2Constants;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2SourceEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobRequest;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.JobResponse;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset.Bulk2SourceOffset;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset.Bulk2SourceOffsetSlice;
import com.univocity.parsers.csv.CsvParser;
import com.univocity.parsers.csv.CsvParserSettings;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.commons.io.IOUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2Reader {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2Reader.class);
   private final Bulk2SourceConfigBean configuration;
   private final Bulk2SourceEnvironment environment;
   private final ExecutorService executorService;

   public Bulk2Reader(Bulk2SourceConfigBean configuration, Bulk2SourceEnvironment environment) {
      this.configuration = configuration;
      this.environment = environment;
      this.executorService = Executors.newFixedThreadPool(1 * configuration.numThreads);
   }

   public void produce(@NotNull Bulk2SourceOffset offset, PushSource.Context context, Bulk2Collector collector, int maxBatchSize) {
      collector.init();
      if (collector.isDestroyed()) {
         throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
      } else {
         if (offset.isComplete()) {
            JobResponse yieldResponse = this.yieldWholeQuery(offset, collector);
            if (collector.isDestroyed()) {
               throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
            }

            JobResponse checkResponse = this.checkWholeQuery(yieldResponse, collector);
            if (collector.isDestroyed()) {
               throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
            }

            JobResponse fetchResponse = this.fetchWholeQuery(yieldResponse, checkResponse);
            if (collector.isDestroyed()) {
               throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
            }

            if (fetchResponse != null) {
               List offsetsList = this.harvestOffsets(fetchResponse);
               this.sliceOffsets(offset, offsetsList);
               offsetsList = null;
               if (collector.isDestroyed()) {
                  throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
               }

               this.strewOffsets(offset, collector, maxBatchSize);
               if (collector.isDestroyed()) {
                  throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
               }

               this.gatherOffsets(offset, context, collector);
            } else {
               offset.getSlices().clear();
               offset.setDone(true);
            }
         } else {
            this.strewOffsets(offset, collector, maxBatchSize);
            if (collector.isDestroyed()) {
               throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
            }

            this.gatherOffsets(offset, context, collector);
         }

      }
   }

   private JobResponse yieldWholeQuery(Bulk2SourceOffset offset, Bulk2Collector collector) {
      JobResponse jobResponse = null;

      try {
         this.environment.getEventsManager().start.set(System.currentTimeMillis());
         Operation operation = this.configuration.queryAll ? Operation.QUERY_ALL : Operation.QUERY;
         String query = collector.prepareOffsetQuery(offset.getCommitOffset() != null ? offset.getCommitOffset() : offset.getInitialOffset());
         Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
         LOG.debug("Initial whole SOQL Query to get the offset column is: {}", query);
         JobRequest jobRequest = (new JobRequest(this.environment)).setOperation(operation).setQuery(query).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY);
         Job job = new Job(this.configuration, this.environment, jobRequest);
         jobResponse = job.yield();
         this.environment.getEventsManager().end.set(System.currentTimeMillis());
         LOG.debug("Whole query completed in {} ms", this.environment.getEventsManager().end.get() - this.environment.getEventsManager().start.get());
         return jobResponse;
      } catch (InterruptedException var9) {
         Thread.currentThread().interrupt();
         this.executorService.shutdownNow();
         throw new StageException(Errors.FORCE_56, new Object[]{var9});
      }
   }

   private JobResponse checkWholeQuery(JobResponse yieldResponse, Bulk2Collector collector) {
      JobResponse jobResponse = null;

      do {
         if (collector.isDestroyed()) {
            throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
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
               LOG.debug("Waiting {} milliseconds for whole query job {} to complete...", this.configuration.pollInterval, yieldResponse.getId());

               try {
                  Thread.sleep((long)this.configuration.pollInterval);
               } catch (InterruptedException var8) {
                  throw new StageException(Errors.FORCE_56, new Object[0]);
               }
            }
         } catch (InterruptedException var9) {
            Thread.currentThread().interrupt();
            this.executorService.shutdownNow();
            throw new StageException(Errors.FORCE_56, new Object[]{var9});
         }
      } while(jobResponse.state.isRunning());

      return jobResponse;
   }

   private JobResponse fetchWholeQuery(JobResponse yieldResponse, JobResponse checkResponse) {
      JobResponse jobResponse = null;

      try {
         if (checkResponse.numberRecordsProcessed > 0) {
            LOG.debug("Whole query Job {} yielded {} records to process", yieldResponse.getId(), checkResponse.getNumberRecordsProcessed());
            this.environment.getEventsManager().triggered.set(false);
            Double apiVersion = Double.valueOf(this.configuration.connection.apiVersion);
            JobRequest jobRequest = (new JobRequest(this.environment)).setApiVersion(apiVersion).setJobSelector(JobSelector.QUERY).setJobId(yieldResponse.getId());
            Job job = new Job(this.configuration, this.environment, jobRequest);
            jobResponse = job.fetch();
         } else {
            LOG.debug("Whole query Job {} yielded no records to process", yieldResponse.getId());
            this.environment.getEventsManager().handleEvents();
         }

         return jobResponse;
      } catch (InterruptedException var7) {
         Thread.currentThread().interrupt();
         this.executorService.shutdownNow();
         throw new StageException(Errors.FORCE_56, new Object[]{var7});
      }
   }

   private List harvestOffsets(JobResponse fetchResponse) {
      try {
         CsvParserSettings settings = new CsvParserSettings();
         settings.setHeaderExtractionEnabled(true);
         CsvParser parser = new CsvParser(settings);
         InputStreamReader stream = new InputStreamReader(IOUtils.toBufferedInputStream(fetchResponse.getInputStream()));
         List offsetsList = parser.parseAll(stream);
         parser.stopParsing();

         try {
            if (fetchResponse.getInputStream() != null) {
               fetchResponse.getInputStream().close();
            }

            if (stream != null) {
               stream.close();
            }

            fetchResponse.setInputStream(null);
            stream = null;
         } catch (Exception var7) {
         }

         return offsetsList;
      } catch (IOException var8) {
         throw new StageException(Errors.FORCE_64, new Object[]{var8});
      }
   }

   private void sliceOffsets(Bulk2SourceOffset offset, List offsetsList) {
      Map offsetsSlices = new LinkedHashMap();
      int totalOffsets = offsetsList.size();
      int sliceOffsets = Math.max(10000, this.configuration.maxRecords);
      int startingPosition = 0;

      int stoppingPosition;
      for(int stoppingPosition = true; startingPosition < totalOffsets; startingPosition = stoppingPosition + 1) {
         stoppingPosition = startingPosition + sliceOffsets - 1;
         if (stoppingPosition >= totalOffsets) {
            stoppingPosition = totalOffsets - 1;
         }

         Bulk2SourceOffsetSlice slice = (new Bulk2SourceOffsetSlice()).setInitialPosition(startingPosition).setFinalPosition(stoppingPosition).setInitialOffset(((String[])offsetsList.get(startingPosition))[0]).setFinalOffset(((String[])offsetsList.get(stoppingPosition))[0]);
         String thread = String.format("Salesforce Bulk API 2 slice from %s to %s", slice.getInitialOffset(), slice.getFinalOffset());
         slice.threadName = thread;
         offsetsSlices.put(thread, slice);
      }

      offset.setSlices(offsetsSlices);
      if (offsetsList.size() > 0) {
         offset.setInitialOffset(((String[])offsetsList.get(0))[0]);
         offset.setFinalOffset(((String[])offsetsList.get(offsetsList.size() - 1))[0]);
      }

      offset.setCommitOffset(null);
      offset.setDone(false);
   }

   private void strewOffsets(Bulk2SourceOffset offset, Bulk2Collector collector, int maxBatchSize) {
      offset.getSlices().forEach((thread, slice) -> {
         if (slice.getCommitOffset() != null && slice.getCommitOffset().equals(slice.getFinalOffset())) {
            LOG.debug("Salesforce Bulk 2 API partition job thread already done: {} ", thread);
            slice.setDone(true);
         } else {
            LOG.debug("Starting Salesforce Bulk 2 API partition job thread {} ", thread);
            slice.setFuture(CompletableFuture.supplyAsync(new Bulk2SourceSupplier(this.configuration, this.environment, collector, slice, maxBatchSize), this.executorService).exceptionally((exception) -> {
               throw new StageException(Errors.FORCE_55, new Object[]{exception});
            }));
         }

      });
   }

   private void gatherOffsets(Bulk2SourceOffset offset, PushSource.Context context, Bulk2Collector collector) {
      if (offset.getSlices().isEmpty()) {
         LOG.debug("No records returned from global query. Generating an empty batch.");
         collector.endBatch(collector.startBatch());
      } else {
         LOG.debug("Dispatched {} partial query jobs. Waiting for them to complete.", offset.getSlices().size());
         offset.getSlices().forEach((thread, slice) -> {
            LOG.debug("Checking partial query job: {} ", thread);
            String jobOffset = null;

            while(jobOffset == null && !context.isStopped()) {
               try {
                  if (slice.getFuture() == null) {
                     jobOffset = slice.getCommitOffset();
                  } else {
                     jobOffset = (String)slice.getFuture().get(60L, TimeUnit.SECONDS);
                  }

                  if (jobOffset != null) {
                     offset.setCommitOffset(jobOffset);
                  }

                  LOG.debug("Check result for partial query job: {} - {}", thread, jobOffset);
               } catch (InterruptedException var8) {
                  throw new StageException(Errors.FORCE_56, new Object[]{var8});
               } catch (ExecutionException var9) {
                  throw new StageException(Errors.FORCE_55, new Object[]{var9});
               } catch (TimeoutException var10) {
                  LOG.debug("Waiting for next check of partial query job: {} - {} - {}", new Object[]{thread, slice, Bulk2Constants.FUTURE_GET_SLEEP});
                  LOG.debug("Partial query job slice info: {} - {}", thread, slice.extendedString());

                  try {
                     Thread.sleep(Bulk2Constants.FUTURE_GET_SLEEP);
                  } catch (InterruptedException var7) {
                     throw new StageException(Errors.FORCE_56, new Object[0]);
                  }
               }
            }

         });
         offset.setDone(true);
      }

      LOG.debug("All partial query jobs have finished! Moving on...");
   }

   public void destroy() {
      if (this.executorService != null) {
         this.executorService.shutdownNow();
      }

   }
}
