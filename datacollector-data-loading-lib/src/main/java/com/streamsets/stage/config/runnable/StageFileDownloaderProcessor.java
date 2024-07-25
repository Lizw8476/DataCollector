package com.streamsets.stage.config.runnable;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.StageFilePurger;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StageFileDownloaderProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(StageFileDownloaderProcessor.class);
   public static final String SNOWFLAKE_BULK_READER_THREAD_PREFIX = "Snowflake Bulk Source Stage File Reader Runner - ";
   public static final String SNOWFLAKE_BULK_PROCESSOR_THREAD_PREFIX = "Snowflake Bulk Source Stage File Processor Runner - ";
   private final Stage.Context context;
   private final int stageFileReaderPoolSize;
   private final int stageFileProcessorPoolSize;
   private final StageFileAccessor stageFileAccessor;
   private final StageFilePurger stageFilePurger;
   private final RecordProcessor recordProcessor;
   private final ExecutorService readerExecutor;
   private final ExecutorService processorExecutor;
   private final ExecutorCompletionService readerCompletionService;
   private final ExecutorCompletionService processorCompletionService;
   private ConcurrentLinkedQueue stagedFileNameQueue;
   private ArrayBlockingQueue localFileQueue;

   public StageFileDownloaderProcessor(Stage.Context context, int stageFileReaderPoolSize, int stageFileProcessorPoolSize, StageFileAccessor stageFileAccessor, StageFilePurger stageFilePurger, RecordProcessor recordProcessor) {
      this.context = context;
      this.stageFileReaderPoolSize = stageFileReaderPoolSize;
      this.stageFileProcessorPoolSize = stageFileProcessorPoolSize;
      this.stageFileAccessor = stageFileAccessor;
      this.stageFilePurger = stageFilePurger;
      this.recordProcessor = recordProcessor;
      this.readerExecutor = new SafeScheduledExecutorService(stageFileReaderPoolSize, "Snowflake Bulk Source Stage File Reader Runner - ");
      this.processorExecutor = new SafeScheduledExecutorService(stageFileProcessorPoolSize, "Snowflake Bulk Source Stage File Processor Runner - ");
      this.readerCompletionService = new ExecutorCompletionService(this.readerExecutor);
      this.processorCompletionService = new ExecutorCompletionService(this.processorExecutor);
   }

   public void readAndProcessFiles(List stagedFiles) {
      this.stagedFileNameQueue = new ConcurrentLinkedQueue(stagedFiles);
      this.localFileQueue = new ArrayBlockingQueue(this.stagedFileNameQueue.size());

      try {
         int i;
         for(i = 0; i < this.stageFileReaderPoolSize; ++i) {
            this.readerCompletionService.submit(this.getStageFileReader(), null);
         }

         for(i = 0; i < this.stageFileProcessorPoolSize; ++i) {
            this.processorCompletionService.submit(this.getLocalFileProcessor(), null);
         }

         for(i = 0; i < this.stageFileReaderPoolSize; ++i) {
            this.waitForCompletion(this.readerCompletionService);
         }

         for(i = 0; i < this.stageFileProcessorPoolSize; ++i) {
            this.localFileQueue.put(new PoissonPill());
            this.waitForCompletion(this.processorCompletionService);
         }
      } catch (InterruptedException var6) {
         Thread.currentThread().interrupt();
      } finally {
         this.shutdownExecutor(this.readerExecutor);
         this.shutdownExecutor(this.processorExecutor);
         this.stagedFileNameQueue = null;
         this.localFileQueue = null;
      }

   }

   private Runnable getStageFileReader() {
      return () -> {
         while(true) {
            if (!this.context.isStopped()) {
               String stagedFileName = null;

               try {
                  stagedFileName = (String)this.stagedFileNameQueue.poll();
                  if (stagedFileName != null) {
                     File localFile = this.stageFileAccessor.read(stagedFileName);
                     this.localFileQueue.put(localFile);
                     continue;
                  }
               } catch (InterruptedException var6) {
                  Thread.currentThread().interrupt();
                  continue;
               } finally {
                  if (stagedFileName != null) {
                     this.cleanUpStagedFile(stagedFileName);
                  }

               }
            }

            return;
         }
      };
   }

   private void cleanUpStagedFile(String stagedFileName) {
      try {
         this.stageFilePurger.purge(stagedFileName);
      } catch (Exception var3) {
         LOG.error(DataLoadingErrors.DATA_LOADING_45.getMessage(), var3);
      }

   }

   private Runnable getLocalFileProcessor() {
      return () -> {
         while(true) {
            if (!this.context.isStopped()) {
               File localFile = null;

               try {
                  localFile = (File)this.localFileQueue.take();
                  if (!(localFile instanceof PoissonPill)) {
                     this.recordProcessor.processFile(localFile);
                     continue;
                  }
               } catch (InterruptedException var6) {
                  Thread.currentThread().interrupt();
                  continue;
               } finally {
                  if (localFile != null && !(localFile instanceof PoissonPill)) {
                     this.cleanUpLocalFile(localFile);
                  }

               }
            }

            return;
         }
      };
   }

   private void cleanUpLocalFile(File localFile) {
      try {
         Files.deleteIfExists(localFile.toPath());
      } catch (IOException var3) {
         LOG.error(DataLoadingErrors.DATA_LOADING_44.getMessage(), localFile.getName(), var3);
      }

   }

   private void waitForCompletion(ExecutorCompletionService completionService) {
      try {
         completionService.take().get();
      } catch (ExecutionException var4) {
         LOG.error("ExecutionException when attempting to wait for all runnables to complete, after context was stopped: {}", var4.getMessage(), var4);
         Throwable rootCause = Throwables.getRootCause(var4);
         if (rootCause instanceof StageException) {
            throw (StageException)rootCause;
         }

         throw new StageException(DataLoadingErrors.DATA_LOADING_43, new Object[]{rootCause});
      } catch (InterruptedException var5) {
         LOG.error("InterruptedException when attempting to wait for all runnables to complete, after context was stopped: {}", var5.getMessage(), var5);
         Thread.currentThread().interrupt();
      }

   }

   private void shutdownExecutor(ExecutorService executor) {
      Optional.ofNullable(executor).ifPresent((e) -> {
         if (!e.isTerminated()) {
            e.shutdownNow();
         }

      });
   }

   public interface RecordProcessor {
      void processFile(File var1);
   }

   private static class PoissonPill extends File {
      public PoissonPill() {
         super("");
      }
   }
}
