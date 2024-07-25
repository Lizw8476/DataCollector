package com.streamsets.pipeline.stage.origin.datalake;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.dirspooler.filesystem.DirectorySpooler;
import com.streamsets.pipeline.lib.dirspooler.filesystem.PathMatcherMode;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFile;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFileSystem;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureDirectorySpooler extends DirectorySpooler {
   private static final Logger LOG = LoggerFactory.getLogger(AzureDirectorySpooler.class);

   public AzureDirectorySpooler(PushSource.Context context, String spoolDir, int maxSpoolFiles, int maxTotalSpoolFiles, String pattern, PathMatcherMode pathMatcherMode, DirectorySpooler.FilePostProcessing postProcessing, String archiveDir, long archiveRetentionMillis, String errorArchiveDir, boolean waitForPathAppearance, boolean useLastModified, boolean processSubdirectories, int fileProcessingDelay, long spoolingPeriodSec, WrappedFileSystem fs, boolean ignoreTmpFiles) {
      super(context, spoolDir, maxSpoolFiles, maxTotalSpoolFiles, pattern, pathMatcherMode, postProcessing, archiveDir, archiveRetentionMillis, errorArchiveDir, waitForPathAppearance, useLastModified, processSubdirectories, fileProcessingDelay, spoolingPeriodSec, fs, ignoreTmpFiles);
   }

   protected void findAndQueueFiles(boolean includeStartingFile, boolean checkCurrent) throws IOException {
      if (this.filesQueue.size() >= this.maxSpoolFiles) {
         LOG.warn("Exceeded max number '{}' of spool files in directory", this.maxSpoolFiles);
      } else {
         LOG.trace("Scanning directory for files and dirs...");
         List files = this.fs.walkDirectory(this.spoolDirPath, this.currentFile, includeStartingFile, this.useLastModified);
         LOG.trace("Found {} files during scanning...", files.size());
         Iterator var4 = files.iterator();

         while(var4.hasNext()) {
            WrappedFile file = (WrappedFile)var4.next();
            LOG.trace("findAndQueueFiles: '{}'", file.getAbsolutePath());
            if (!this.running) {
               return;
            }

            try {
               if (this.currentFile != null && (this.initialFile == null || this.fs.compare(this.currentFile, this.initialFile, this.useLastModified) != 0) && this.fs.compare(file, this.currentFile, this.useLastModified) <= 0) {
                  LOG.trace("Discarding file {} because it is already older than currentFile", file.getAbsolutePath());
               } else if (!this.fs.isDirectory(file)) {
                  this.closeLock.writeLock().lock();
                  this.addFileToQueue(file, checkCurrent);
                  this.closeLock.writeLock().unlock();
               }
            } catch (Exception var7) {
               LOG.error("findAndQueueFiles(): newDirectoryStream failed. " + var7.getMessage(), var7);
            }
         }

         this.spoolQueueMeter.mark((long)this.filesQueue.size());
         this.pendingFilesCounter.inc((long)this.filesQueue.size() - this.pendingFilesCounter.getCount());
         LOG.trace("Priority queue has '{}' files.", this.filesQueue.size());
      }
   }

   public static class Builder extends DirectorySpooler.Builder {
      public DirectorySpooler build() {
         this.checkArguments();
         return new AzureDirectorySpooler(this.context, this.spoolDir, this.maxSpoolFiles, this.maxTotalSpoolFiles, this.pattern, this.pathMatcherMode, this.postProcessing, this.archiveDir, this.archiveRetentionMillis, this.errorArchiveDir, this.waitForPathAppearance, this.useLastModifiedTimestamp, this.processSubdirectories, this.fileProcessingDelay, this.spoolingPeriodSec, this.fs, this.ignoreTmpFiles);
      }
   }
}
