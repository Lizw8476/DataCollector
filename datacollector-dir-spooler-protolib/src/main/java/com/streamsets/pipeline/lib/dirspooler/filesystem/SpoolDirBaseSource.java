package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class SpoolDirBaseSource extends BasePushSource {
   public static final String OFFSET_VERSION_ONE = "1";
   public static final String SPOOLDIR_CONFIG_BEAN_PREFIX = "conf.";
   public static final String SPOOLDIR_DATAFORMAT_CONFIG_PREFIX = "conf.dataFormatConfig.";
   private static final Logger LOG = LoggerFactory.getLogger(SpoolDirBaseSource.class);
   private static final int MB = 1024;
   private static final int MIN_OVERRUN_LIMIT = 65536;
   protected static String GROUPS_POST_PROCESSING_CONFIG_NAME;
   protected static String GROUP_FILE_CONFIG_NAME;
   protected String lastSourceFileName;
   protected DirectorySpooler spooler;
   protected boolean useLastModified;
   protected SpoolDirConfigBean conf;
   private int numberOfThreads;
   private ExecutorService executorService;
   private WrappedFileSystem fs;
   protected SpoolDirBaseContext spoolDirBaseContext;

   public abstract WrappedFileSystem getFs();

   public abstract Map handleLastSourceOffset(Map var1, PushSource.Context var2) throws StageException;

   public int getNumberOfThreads() {
      return this.numberOfThreads;
   }

   protected List init() {
      List issues = super.init();
      this.fs = this.getFs();
      this.numberOfThreads = this.conf.numberOfThreads;
      this.spoolDirBaseContext = new SpoolDirBaseContext((PushSource.Context)this.getContext(), this.numberOfThreads);
      this.lastSourceFileName = null;
      this.conf.dataFormatConfig.checkForInvalidAvroSchemaLookupMode(this.conf.dataFormat, "conf.dataFormat", this.getContext(), issues);
      boolean waitForPathToBePresent = !this.validateDir(this.conf.spoolDir, GROUP_FILE_CONFIG_NAME, "conf.spoolDir", issues, !this.conf.allowLateDirectory);
      if (this.conf.overrunLimit * 1024 < 65536) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(GROUP_FILE_CONFIG_NAME, "conf.overrunLimit", Errors.SPOOLDIR_06, new Object[0]));
      }

      this.validateFilePattern(issues);
      this.validateInitialFileToProcess(issues);
      if (this.conf.errorArchiveDir != null && !this.conf.errorArchiveDir.isEmpty()) {
         this.validateDir(this.conf.errorArchiveDir, GROUPS_POST_PROCESSING_CONFIG_NAME, "conf.errorArchiveDir", issues, true);
      }

      if (this.conf.postProcessing == PostProcessingOptions.ARCHIVE) {
         this.validateDir(this.conf.archiveDir, GROUPS_POST_PROCESSING_CONFIG_NAME, "conf.archiveDir", issues, true);
      }

      this.conf.dataFormatConfig.stringBuilderPoolSize = this.conf.numberOfThreads;
      this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, GROUP_FILE_CONFIG_NAME, "conf.dataFormatConfig.", this.conf.overrunLimit * 1024, issues);
      if (issues.isEmpty()) {
         if (((PushSource.Context)this.getContext()).isPreview()) {
            this.conf.poolingTimeoutSecs = 5L;
         }

         try {
            DirectorySpooler.Builder builder = this.getDirectorySpoolerBuilder().setWrappedFileSystem(this.getFs()).setDir(this.conf.spoolDir).setFilePattern(this.conf.filePattern).setMaxSpoolFiles(this.conf.maxSpoolFiles).setMaxTotalSpoolFiles(this.conf.maxTotalSpoolFiles).setPostProcessing(DirectorySpooler.FilePostProcessing.valueOf(this.conf.postProcessing.name())).waitForPathAppearance(waitForPathToBePresent).processSubdirectories(this.conf.processSubdirectories).setFileProcessingDelay(this.conf.fileProcessingDelay).setSpoolingPeriodSec(this.conf.spoolingPeriod).setIgnoreTmpFiles(this.conf.ignoreTmpFiles);
            if (this.conf.postProcessing == PostProcessingOptions.ARCHIVE) {
               builder.setArchiveDir(this.conf.archiveDir);
               builder.setArchiveRetention(this.conf.retentionTimeMins);
            }

            if (this.conf.errorArchiveDir != null && !this.conf.errorArchiveDir.isEmpty()) {
               builder.setErrorArchiveDir(this.conf.errorArchiveDir);
            }

            builder.setPathMatcherMode(this.conf.pathMatcherMode);
            builder.setContext((PushSource.Context)this.getContext());
            this.useLastModified = this.conf.useLastModified == FileOrdering.TIMESTAMP;
            builder.setUseLastModifiedTimestamp(this.useLastModified);
            this.spooler = builder.build();
            this.spooler.init(this.conf.initialFileToProcess);
         } catch (StageException var4) {
            if (!var4.getErrorCode().equals(Errors.SPOOLDIR_50)) {
               throw var4;
            }

            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(GROUP_FILE_CONFIG_NAME, "conf.maxTotalSpoolFiles", var4.getErrorCode(), new Object[]{this.conf.maxTotalSpoolFiles}));
         } catch (IOException var5) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(GROUP_FILE_CONFIG_NAME, "conf.spoolDir", Errors.SPOOLDIR_32, new Object[]{this.conf.filePattern}));
         }
      }

      return issues;
   }

   protected DirectorySpooler.Builder getDirectorySpoolerBuilder() {
      return new DirectorySpooler.Builder();
   }

   private boolean validateDir(String dir, String group, String config, List issues, boolean addDirPresenceIssues) {
      return this.validateDirPresenceAndPermissions(dir, group, config, issues, addDirPresenceIssues);
   }

   private boolean validateDirPresenceAndPermissions(String dir, String group, String config, List issues, boolean addDirPresenceIssues) {
      if (SpoolDirUtil.isGlobPattern(dir)) {
         dir = SpoolDirUtil.truncateGlobPatternDirectory(dir);
      }

      List issuesToBeAdded = new ArrayList();
      boolean isValid = true;

      try {
         WrappedFile fDir = this.fs.getFile(dir);
         if (!this.fs.exists(fDir)) {
            issuesToBeAdded.add(((PushSource.Context)this.getContext()).createConfigIssue(group, config, Errors.SPOOLDIR_12, new Object[]{dir}));
            isValid = false;
         } else if (!this.fs.isDirectory(fDir)) {
            issuesToBeAdded.add(((PushSource.Context)this.getContext()).createConfigIssue(group, config, Errors.SPOOLDIR_13, new Object[]{dir}));
            isValid = false;
         } else if (!fDir.canRead()) {
            issuesToBeAdded.add(((PushSource.Context)this.getContext()).createConfigIssue(group, config, Errors.SPOOLDIR_38, new Object[]{dir}));
            isValid = false;
         }
      } catch (IOException var9) {
         issuesToBeAdded.add(((PushSource.Context)this.getContext()).createConfigIssue(group, config, Errors.SPOOLDIR_36, new Object[]{dir, var9}));
         isValid = false;
      }

      if (addDirPresenceIssues) {
         issues.addAll(issuesToBeAdded);
      }

      return isValid;
   }

   private void validateFilePattern(List issues) {
      try {
         this.getFs().patternMatches("dummy");
      } catch (Exception var3) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(GROUP_FILE_CONFIG_NAME, "conf.filePattern", Errors.SPOOLDIR_16, new Object[]{this.conf.filePattern, var3.toString(), var3}));
      }

   }

   private void validateInitialFileToProcess(List issues) {
      if (this.conf.initialFileToProcess != null && !this.conf.initialFileToProcess.isEmpty()) {
         WrappedFile file = null;

         try {
            file = this.fs.getFile(this.conf.initialFileToProcess);
         } catch (IOException var4) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(GROUP_FILE_CONFIG_NAME, "conf.initialFileToProcess", Errors.SPOOLDIR_36, new Object[]{this.conf.initialFileToProcess, var4}));
         }

         if (!this.fs.patternMatches(file.getFileName())) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(GROUP_FILE_CONFIG_NAME, "conf.initialFileToProcess", Errors.SPOOLDIR_18, new Object[]{this.conf.initialFileToProcess, this.conf.filePattern}));
         }
      }

   }

   public void destroy() {
      this.shutdownExecutorIfNeeded();
      this.executorService = null;
      if (this.spooler != null) {
         this.spooler.destroy();
      }

      super.destroy();
   }

   public DirectorySpooler getSpooler() {
      return this.spooler;
   }

   public String getLastSourceFileName() {
      return this.lastSourceFileName;
   }

   public void produce(Map lastSourceOffset, int maxBatchSize) throws StageException {
      int batchSize = Math.min(this.conf.batchSize, maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.conf.batchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.SPOOLDIR_37, new Object[]{this.conf.batchSize, maxBatchSize});
      }

      Map newSourceOffset = this.handleLastSourceOffset(lastSourceOffset, (PushSource.Context)this.getContext());

      try {
         this.executorService = new SafeScheduledExecutorService(this.numberOfThreads, "Spool Directory Runner - ");
         ExecutorCompletionService completionService = new ExecutorCompletionService(this.executorService);
         IntStream.range(0, this.numberOfThreads).forEach((threadNumber) -> {
            SpoolDirRunnable runnable = this.getSpoolDirRunnable(threadNumber, batchSize, newSourceOffset);
            completionService.submit(runnable, null);
         });

         for(int i = 0; i < this.getNumberOfThreads(); ++i) {
            try {
               completionService.take().get();
            } catch (ExecutionException var13) {
               LOG.error("ExecutionException when attempting to wait for all runnables to complete, after context was stopped: {}", var13.getMessage(), var13);
               Throwable rootCause = Throwables.getRootCause(var13);
               if (this.spooler != null && this.spooler.getDestroyCause() != null) {
                  rootCause = this.spooler.getDestroyCause();
               }

               if (rootCause instanceof StageException) {
                  throw (StageException)rootCause;
               }

               throw new StageException(Errors.SPOOLDIR_35, new Object[]{rootCause});
            } catch (InterruptedException var14) {
               LOG.error("InterruptedException when attempting to wait for all runnables to complete, after context was stopped: {}", var14.getMessage(), var14);
               Thread.currentThread().interrupt();
            }
         }
      } finally {
         this.shutdownExecutorIfNeeded();
      }

   }

   private void shutdownExecutorIfNeeded() {
      Optional.ofNullable(this.executorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down executor service");
            executor.shutdown();
         }

      });
   }

   public SpoolDirRunnable getSpoolDirRunnable(int threadNumber, int batchSize, Map lastSourceOffset) {
      return (new SpoolDirRunnableBuilder()).context((PushSource.Context)this.getContext()).threadNumber(threadNumber).batchSize(batchSize).offsets(lastSourceOffset).lastSourcFileName(this.getLastSourceFileName()).spooler(this.getSpooler()).conf(this.conf).wrappedFileSystem(this.getFs()).spoolDirBaseContext(this.spoolDirBaseContext).build();
   }
}
