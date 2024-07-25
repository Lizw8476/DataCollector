package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Meter;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.File;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DirectorySpooler {
   private static final Logger LOG = LoggerFactory.getLogger(DirectorySpooler.class);
   private static final String PENDING_FILES = "pending.files";
   private static final Integer FILES_ADDED_TO_QUEUE_BATCH = 10000;
   private final PushSource.Context context;
   private final String spoolDir;
   protected final int maxSpoolFiles;
   protected final int maxTotalSpoolFiles;
   private final String pattern;
   private final PathMatcherMode pathMatcherMode;
   private final FilePostProcessing postProcessing;
   private final String archiveDir;
   private final long archiveRetentionMillis;
   private final String errorArchiveDir;
   protected final boolean useLastModified;
   private final Comparator pathComparator;
   protected final boolean processSubdirectories;
   private final int fileProcessingDelay;
   private final long spoolingPeriodSec;
   protected final WrappedFileSystem fs;
   protected final boolean ignoreTmpFiles;
   protected final ReadWriteLock closeLock;
   private final long intervalMillis;
   private Exception destroyCauseException;
   protected volatile WrappedFile currentFile;
   protected WrappedFile initialFile;
   protected WrappedFile spoolDirPath;
   private WrappedFile archiveDirPath;
   private WrappedFile errorArchiveDirPath;
   protected PriorityBlockingQueueWrapper filesQueue;
   private ScheduledExecutorService scheduledExecutor;
   private boolean waitForPathAppearance;
   protected Meter spoolQueueMeter;
   protected Counter pendingFilesCounter;
   protected volatile boolean running;
   volatile FilePurger purger;
   volatile FileFinder finder;
   private Set filesBeingProcessed;

   public DirectorySpooler(PushSource.Context context, String spoolDir, int maxSpoolFiles, int maxTotalSpoolFiles, String pattern, PathMatcherMode pathMatcherMode, FilePostProcessing postProcessing, String archiveDir, long archiveRetentionMillis, String errorArchiveDir, boolean processSubdirectories, int fileProcessingDelay) {
      this(context, spoolDir, maxSpoolFiles, maxTotalSpoolFiles, pattern, pathMatcherMode, postProcessing, archiveDir, archiveRetentionMillis, errorArchiveDir, true, false, processSubdirectories, fileProcessingDelay, 5L, null, true);
   }

   public DirectorySpooler(PushSource.Context context, String spoolDir, int maxSpoolFiles, int maxTotalSpoolFiles, String pattern, PathMatcherMode pathMatcherMode, FilePostProcessing postProcessing, String archiveDir, long archiveRetentionMillis, String errorArchiveDir, boolean waitForPathAppearance, boolean useLastModified, boolean processSubdirectories, int fileProcessingDelay, long spoolingPeriodSec, WrappedFileSystem fs, boolean ignoreTmpFiles) {
      this.closeLock = new ReentrantReadWriteLock();
      this.context = context;
      this.spoolDir = spoolDir;
      this.maxSpoolFiles = maxSpoolFiles;
      this.maxTotalSpoolFiles = maxTotalSpoolFiles;
      this.pattern = pattern;
      this.pathMatcherMode = pathMatcherMode;
      this.postProcessing = postProcessing;
      this.archiveDir = archiveDir;
      this.archiveRetentionMillis = archiveRetentionMillis;
      this.errorArchiveDir = errorArchiveDir;
      this.waitForPathAppearance = waitForPathAppearance;
      this.useLastModified = useLastModified;
      this.processSubdirectories = processSubdirectories;
      this.fileProcessingDelay = fileProcessingDelay;
      this.spoolingPeriodSec = spoolingPeriodSec;
      this.fs = fs;
      this.ignoreTmpFiles = ignoreTmpFiles;
      this.pathComparator = fs.getComparator(useLastModified);
      this.intervalMillis = 5000L;
   }

   private void checkBaseDir(WrappedFile path) throws IOException {
      Preconditions.checkState(path.isAbsolute(), Utils.formatL("Path '{}' is not an absolute path", new Object[]{path}));
      if (SpoolDirUtil.isGlobPattern(path.getAbsolutePath())) {
         String absolutePath = SpoolDirUtil.truncateGlobPatternDirectory(path.getAbsolutePath());
         Preconditions.checkState(this.fs.exists(this.fs.getFile(absolutePath)), Utils.formatL("Path '{}' does not exist", new Object[]{path}));
         Preconditions.checkState(this.fs.isDirectory(this.fs.getFile(absolutePath)), Utils.formatL("Path '{}' is not a directory", new Object[]{path}));
      } else {
         Preconditions.checkState(this.fs.exists(path), Utils.formatL("Path '{}' does not exist", new Object[]{path}));
         Preconditions.checkState(this.fs.isDirectory(path), Utils.formatL("Path '{}' is not a directory", new Object[]{path}));
      }

   }

   public void init(String sourceFile) {
      try {
         this.spoolDirPath = this.fs.getFile(this.spoolDir);
         this.filesQueue = new PriorityBlockingQueueWrapper(this.pathComparator);
         this.filesBeingProcessed = ConcurrentHashMap.newKeySet();
         this.spoolQueueMeter = this.context.createMeter("spoolQueue");
         this.pendingFilesCounter = this.context.createCounter("pending.files");
         if (StringUtils.isEmpty(sourceFile)) {
            this.currentFile = null;
         } else {
            this.currentFile = this.fs.getFile(this.spoolDir, sourceFile);
            if (this.currentFile.getParent() == null || !this.currentFile.getParent().contains(this.spoolDirPath.toString())) {
               this.currentFile = this.fs.getFile(this.spoolDirPath.toString(), sourceFile);
            }

            this.initialFile = this.currentFile;
            if (this.fs.exists(this.initialFile)) {
               this.filesQueue.add(this.initialFile);
               this.spoolQueueMeter.mark();
            }
         }

         if (!this.waitForPathAppearance) {
            this.checkBaseDir(this.spoolDirPath);
         }

         if (this.postProcessing == DirectorySpooler.FilePostProcessing.ARCHIVE) {
            this.archiveDirPath = this.fs.getFile(this.archiveDir);
            this.checkBaseDir(this.archiveDirPath);
         }

         if (this.errorArchiveDir != null) {
            this.errorArchiveDirPath = this.fs.getFile(this.errorArchiveDir);
            this.checkBaseDir(this.errorArchiveDirPath);
         }

         LOG.debug("Spool directory '{}', file pattern '{}', current file '{}'", new Object[]{this.spoolDirPath, this.pattern, this.currentFile});
         String extraInfo = "";
         if (this.postProcessing == DirectorySpooler.FilePostProcessing.ARCHIVE) {
            extraInfo = Utils.format(", archive directory '{}', retention '{}' minutes", new Object[]{this.archiveDirPath, this.archiveRetentionMillis / 60L / 1000L});
         }

         LOG.debug("Post processing mode '{}'{}", this.postProcessing, extraInfo);
         if (!this.waitForPathAppearance) {
            this.startSpooling();
         }

      } catch (IOException var3) {
         this.destroy();
         throw new RuntimeException(var3);
      }
   }

   private void startSpooling() throws IOException {
      this.running = true;
      this.scheduledExecutor = new SafeScheduledExecutorService(1, "directory-dirspooler");
      this.findAndQueueFiles(true, false);
      this.finder = new FileFinder();
      this.scheduledExecutor.scheduleAtFixedRate(this.finder, this.spoolingPeriodSec, this.spoolingPeriodSec, TimeUnit.SECONDS);
      if (this.postProcessing == DirectorySpooler.FilePostProcessing.ARCHIVE && this.archiveRetentionMillis > 0L) {
         this.purger = new FilePurger();
         this.scheduledExecutor.scheduleAtFixedRate(this.purger, 1L, 1L, TimeUnit.MINUTES);
      }

   }

   public void destroy(Exception causeDestroy) {
      this.destroyCauseException = causeDestroy;
      this.destroy();
   }

   public void destroy() {
      this.running = false;

      try {
         if (this.scheduledExecutor != null) {
            this.scheduledExecutor.shutdownNow();
            this.scheduledExecutor = null;
         }
      } catch (RuntimeException var2) {
         LOG.warn("Error during scheduledExecutor.shutdownNow(), {}", var2.getMessage(), var2);
      }

   }

   public boolean isRunning() {
      return this.running;
   }

   public PushSource.Context getContext() {
      return this.context;
   }

   public String getSpoolDir() {
      return this.spoolDir;
   }

   public int getMaxSpoolFiles() {
      return this.maxSpoolFiles;
   }

   public int getMaxTotalSpoolFiles() {
      return this.maxTotalSpoolFiles;
   }

   public String getFilePattern() {
      return this.pattern;
   }

   public FilePostProcessing getPostProcessing() {
      return this.postProcessing;
   }

   public String getArchiveDir() {
      return this.archiveDir;
   }

   public void addFileBeingProcessed(WrappedFile file) {
      if (file != null && !this.filesBeingProcessed.contains(file)) {
         this.filesBeingProcessed.add(file);
      }

   }

   public void removeFileBeingProcessed(WrappedFile file) {
      if (file != null) {
         this.filesBeingProcessed.remove(file);
      }

   }

   public void doPostProcessing(WrappedFile file) {
      switch (this.postProcessing) {
         case NONE:
            LOG.debug("Previous file '{}' remains in spool directory", file);
            break;
         case DELETE:
            try {
               if (this.fs.exists(file)) {
                  LOG.debug("Deleting file '{}'", file);
                  this.fs.delete(file);
               } else {
                  LOG.error("failed to delete file '{}'", file);
               }
               break;
            } catch (IOException var4) {
               throw new RuntimeException(Utils.format("Could not delete file '{}', {}", new Object[]{file, var4.toString()}), var4);
            }
         case ARCHIVE:
            try {
               if (this.fs.exists(file)) {
                  LOG.debug("Archiving file '{}'", file);
                  this.moveIt(file, this.archiveDirPath);
               } else {
                  LOG.error("failed to Archive file '{}'", file);
               }
               break;
            } catch (IOException var3) {
               throw new RuntimeException(Utils.format("Could not move file '{}' to archive dir {}, {}", new Object[]{file, this.archiveDirPath, var3.toString()}), var3);
            }
         default:
            LOG.error("poolForFile(): switch failed. postProcesing " + this.postProcessing.name() + " " + this.postProcessing.toString());
      }

      this.removeFileBeingProcessed(file);
   }

   protected void addFileToQueue(WrappedFile file, boolean checkCurrent) throws IOException {
      Preconditions.checkNotNull(file, "file cannot be null");
      if (checkCurrent) {
         boolean currentFileExists = this.currentFile != null && StringUtils.isNotEmpty(this.currentFile.toString());
         boolean invalid = currentFileExists && this.fs.compare(file, this.currentFile, this.useLastModified) < 0;
         if (invalid) {
            String invalidReason;
            if (this.useLastModified) {
               Map currentFileMetadata = this.currentFile.getCustomMetadata();
               Map newFileMetadata = file.getCustomMetadata();
               long currentMtime = (Long)currentFileMetadata.getOrDefault("mtime", this.fs.getLastModifiedTime(this.currentFile));
               long currentCtime = (Long)currentFileMetadata.getOrDefault("ctime", this.fs.getChangedTime(this.currentFile));
               long newMtime = (Long)newFileMetadata.getOrDefault("mtime", this.fs.getLastModifiedTime(file));
               long newCtime = (Long)newFileMetadata.getOrDefault("ctime", this.fs.getLastModifiedTime(file));
               invalidReason = String.format("it is older than the current file (which is '%s' with %s %d, %s %d): %s %d, %s %d", this.currentFile.getAbsolutePath(), "mtime", currentMtime, "ctime", currentCtime, "mtime", newMtime, "ctime", newCtime);
            } else {
               invalidReason = String.format("it is earlier lexicographically than the current file (%s)", this.currentFile.getAbsolutePath());
            }

            LOG.warn("File '{}' cannot be added to the queue; reason: {}", file.getAbsolutePath(), invalidReason);
         }
      }

      if (!this.filesQueue.contains(file) && !this.filesBeingProcessed.contains(file)) {
         if (this.currentFile != null) {
            if (this.fs.compare(file, this.currentFile, this.useLastModified) > 0) {
               this.doAddFileToQueue(file);
            }
         } else {
            this.doAddFileToQueue(file);
         }
      } else {
         LOG.debug("File '{}' already in queue, ignoring", file);
      }

   }

   private void doAddFileToQueue(WrappedFile file) {
      this.filesQueue.add(file);
      this.spoolQueueMeter.mark();
      if (this.filesQueue.size() % FILES_ADDED_TO_QUEUE_BATCH == 0) {
         LOG.info("Added {} files to the queue...", this.filesQueue.size());
      }

   }

   private boolean canPoolFiles() {
      if (this.waitForPathAppearance) {
         try {
            if (this.fs.findDirectoryPathCreationWatcher(Arrays.asList(this.spoolDirPath))) {
               this.waitForPathAppearance = false;
               this.startSpooling();
            }
         } catch (IOException var2) {
            throw new RuntimeException(Utils.format("Some Problem with the file system: {}", new Object[]{var2.toString()}), var2);
         }
      }

      return !this.waitForPathAppearance;
   }

   public synchronized WrappedFile poolForFile(long wait, TimeUnit timeUnit) throws InterruptedException {
      Preconditions.checkArgument(wait >= 0L, "wait must be zero or greater");
      Preconditions.checkNotNull(timeUnit, "timeUnit cannot be null");
      long initial = System.currentTimeMillis();
      long waitInMsec = TimeUnit.MILLISECONDS.convert(wait, timeUnit);

      while(!this.context.isStopped() && System.currentTimeMillis() - initial < waitInMsec && !this.canPoolFiles()) {
         Thread.sleep(this.intervalMillis);
      }

      if (!this.canPoolFiles()) {
         return null;
      } else {
         Preconditions.checkState(this.running, "Spool directory findDirectoryPathCreationWatcher not running");
         WrappedFile next = null;
         LOG.debug("Polling for file, waiting '{}' ms", waitInMsec);

         while(!this.context.isStopped() && System.currentTimeMillis() - initial < waitInMsec && next == null) {
            this.closeLock.readLock().lock();

            try {
               next = this.filesQueue.peek();
               if (next != null) {
                  if (this.filesBeingProcessed.contains(next)) {
                     next = null;
                  } else {
                     this.addFileBeingProcessed(next);
                  }
               }
            } finally {
               LOG.debug("Polling for file returned '{}'", next);
               if (next != null) {
                  this.currentFile = next;
               }

               this.filesQueue.poll();
               this.closeLock.readLock().unlock();
            }

            if (next == null) {
               Thread.sleep(this.intervalMillis);
            }
         }

         this.pendingFilesCounter.inc((long)this.filesQueue.size() - this.pendingFilesCounter.getCount());
         return next;
      }
   }

   public void handleFileAsError(WrappedFile fileToHandle) throws IOException {
      if (this.errorArchiveDirPath != null && !this.context.isPreview()) {
         if (this.fs.exists(fileToHandle)) {
            LOG.error("Archiving file in error '{}' in error archive directory '{}'", fileToHandle, this.errorArchiveDirPath);
            this.moveIt(fileToHandle, this.errorArchiveDirPath);
         } else {
            LOG.error("Wanted to archive file in error '{}' in error archive directory '{}' but file does not exist.", fileToHandle, this.errorArchiveDirPath);
         }
      } else {
         LOG.error("Leaving file in error '{}' in spool directory", fileToHandle);
      }

   }

   private void moveIt(WrappedFile file, WrappedFile destinationRoot) throws IOException {
      String f = file.toString().replaceFirst(this.spoolDirPath.toString(), "");
      WrappedFile dest = this.fs.getFile(destinationRoot.toString(), f);
      if (!file.equals(dest)) {
         this.fs.mkdirs(this.fs.getFile(dest.getParent()));

         try {
            if (this.fs.exists(dest)) {
               this.fs.delete(dest);
            }

            this.fs.move(file, dest);
         } catch (Exception var6) {
            throw new IOException(Utils.format("Can't move {} to {}", new Object[]{file, dest}), var6);
         }
      }

   }

   protected void findAndQueueFiles(boolean includeStartingFile, boolean checkCurrent) throws IOException {
      if (this.filesQueue.size() >= this.maxSpoolFiles) {
         LOG.debug("Exceeded max number '{}' of spool files in directory", this.maxSpoolFiles);
      } else {
         List directories = new ArrayList();
         if (this.processSubdirectories && this.useLastModified) {
            try {
               this.fs.addDirectory(this.spoolDirPath, directories);
            } catch (NoSuchFileException var18) {
               if (this.spoolDirPath.getFileName().compareTo(var18.getFile()) == 0) {
                  throw var18;
               }

               LOG.warn("findAndQueueFiles(): skip missing file: {}", var18.getMessage());
            } catch (Exception var19) {
               throw new IOException(String.format("findAndQueueFiles(): walkFileTree error. currentFile: '%s' %n error message: %s", this.currentFile, var19.getMessage()), var19);
            }
         } else {
            directories.add(this.spoolDirPath);
         }

         Iterator var4 = directories.iterator();

         label177:
         while(var4.hasNext()) {
            WrappedFile dir = (WrappedFile)var4.next();

            try {
               List matchingFile = new ArrayList();
               this.fs.addFiles(dir, this.currentFile, matchingFile, includeStartingFile, this.useLastModified, this.fileProcessingDelay);
               if (!matchingFile.isEmpty()) {
                  if (this.maxTotalSpoolFiles > 0 && matchingFile.size() + this.filesQueue.size() > this.maxTotalSpoolFiles) {
                     throw new StageException(Errors.SPOOLDIR_50, new Object[]{this.maxTotalSpoolFiles});
                  }

                  try {
                     this.closeLock.writeLock().lock();
                     Iterator var7 = matchingFile.iterator();

                     while(true) {
                        while(true) {
                           if (!var7.hasNext()) {
                              continue label177;
                           }

                           WrappedFile file = (WrappedFile)var7.next();
                           if (!this.running) {
                              return;
                           }

                           if (this.ignoreTmpFiles && file.getFileName().startsWith("_tmp_")) {
                              LOG.trace("Discarding file {} because it is a temporary file", file.getAbsolutePath());
                           } else if (this.currentFile != null && (this.initialFile == null || this.fs.compare(this.currentFile, this.initialFile, this.useLastModified) != 0) && this.fs.compare(file, this.currentFile, this.useLastModified) <= 0) {
                              LOG.trace("Discarding file {} because it is already older than currentFile", file.getAbsolutePath());
                           } else if (!this.fs.isDirectory(file)) {
                              LOG.trace("Found file '{}'", file);
                              this.addFileToQueue(file, checkCurrent);
                           }
                        }
                     }
                  } finally {
                     this.closeLock.writeLock().unlock();
                  }
               }
            } catch (NoSuchFileException var16) {
               LOG.warn("findAndQueueFiles(): skip missing file: {}", var16.getMessage());
            } catch (IOException var17) {
               LOG.error("findAndQueueFiles(): newDirectoryStream failed. " + var17.getMessage(), var17);
               this.destroy(var17);
            }
         }

         this.pendingFilesCounter.inc((long)this.filesQueue.size() - this.pendingFilesCounter.getCount());
         LOG.debug("Found '{}' files", this.filesQueue.size());
      }
   }

   public Exception getDestroyCause() {
      return this.destroyCauseException;
   }

   public static enum FilePostProcessing {
      NONE,
      DELETE,
      ARCHIVE;

      // $FF: synthetic method
      private static FilePostProcessing[] $values() {
         return new FilePostProcessing[]{NONE, DELETE, ARCHIVE};
      }
   }

   class FileFinder implements Runnable {
      public FileFinder() {
      }

      public synchronized void run() {
         DirectorySpooler.LOG.debug("Starting file finder from '{}'", DirectorySpooler.this.currentFile);

         try {
            DirectorySpooler.this.findAndQueueFiles(false, true);
         } catch (Exception var2) {
            DirectorySpooler.LOG.warn("Error while scanning directory '{}' for files newer than '{}': {}", new Object[]{DirectorySpooler.this.archiveDirPath, DirectorySpooler.this.currentFile, var2.toString(), var2});
         }

      }
   }

   class FilePurger implements Runnable {
      public void run() {
         DirectorySpooler.LOG.debug("Starting archived files purging");
         long timeThreshold = System.currentTimeMillis() - DirectorySpooler.this.archiveRetentionMillis;
         ArrayList toProcess = new ArrayList();
         int purged = 0;

         try {
            DirectorySpooler.this.fs.archiveFiles(DirectorySpooler.this.archiveDirPath, toProcess, timeThreshold);
            Iterator var5 = toProcess.iterator();

            while(var5.hasNext()) {
               WrappedFile file = (WrappedFile)var5.next();
               if (!DirectorySpooler.this.running) {
                  DirectorySpooler.LOG.debug("Spooler has been destroyed, stopping archived files purging half way");
                  break;
               }

               DirectorySpooler.LOG.debug("Deleting archived file '{}', exceeded retention time", file);

               try {
                  if (DirectorySpooler.this.fs.exists(file)) {
                     DirectorySpooler.this.fs.delete(file);
                     ++purged;
                  }
               } catch (IOException var8) {
                  DirectorySpooler.LOG.warn("Error while deleting file '{}': {}", new Object[]{file, var8.toString(), var8});
               }
            }
         } catch (IOException var9) {
            DirectorySpooler.LOG.warn("Error while scanning directory '{}' for archived files purging: {}", new Object[]{DirectorySpooler.this.archiveDirPath, var9.toString(), var9});
         }

         DirectorySpooler.LOG.debug("Finished archived files purging, deleted '{}' files", purged);
      }
   }

   public static class Builder {
      protected PushSource.Context context;
      protected String spoolDir;
      protected int maxSpoolFiles;
      protected int maxTotalSpoolFiles;
      protected String pattern;
      protected PathMatcherMode pathMatcherMode;
      protected FilePostProcessing postProcessing;
      protected String archiveDir;
      protected long archiveRetentionMillis;
      protected String errorArchiveDir;
      protected boolean waitForPathAppearance;
      protected boolean useLastModifiedTimestamp;
      protected boolean processSubdirectories;
      protected int fileProcessingDelay;
      protected long spoolingPeriodSec;
      protected WrappedFileSystem fs;
      protected boolean ignoreTmpFiles;

      public Builder() {
         this.pathMatcherMode = PathMatcherMode.GLOB;
         this.spoolingPeriodSec = 5L;
         this.postProcessing = DirectorySpooler.FilePostProcessing.NONE;
      }

      public Builder setContext(PushSource.Context context) {
         this.context = (PushSource.Context)Preconditions.checkNotNull(context, "context cannot be null");
         return this;
      }

      public Builder setDir(String dir) throws IOException {
         Preconditions.checkNotNull(this.fs, "WrappedFileSystem cannot be null, setWrappedFileSystem before setDir");
         String spoolDirInput = (String)Preconditions.checkNotNull(dir, "dir cannot be null");
         WrappedFile spoolDirPath = this.fs.getFile(spoolDirInput);
         Preconditions.checkArgument(spoolDirPath.isAbsolute(), Utils.formatL("dir '{}' must be an absolute path", new Object[]{dir}));
         this.spoolDir = spoolDirPath.getAbsolutePath();
         return this;
      }

      public Builder setMaxSpoolFiles(int maxSpoolFiles) {
         Preconditions.checkArgument(maxSpoolFiles > 0, "maxSpoolFiles must be greater than zero");
         this.maxSpoolFiles = maxSpoolFiles;
         return this;
      }

      public Builder setMaxTotalSpoolFiles(int maxTotalSpoolFiles) {
         this.maxTotalSpoolFiles = maxTotalSpoolFiles;
         return this;
      }

      public Builder setFilePattern(String pattern) {
         this.pattern = (String)Preconditions.checkNotNull(pattern, "pattern cannot be null");
         return this;
      }

      public Builder setPathMatcherMode(PathMatcherMode mode) {
         this.pathMatcherMode = (PathMatcherMode)Preconditions.checkNotNull(mode, "path matcher mode cannot be null");
         return this;
      }

      public Builder setPostProcessing(FilePostProcessing postProcessing) {
         this.postProcessing = (FilePostProcessing)Preconditions.checkNotNull(postProcessing, "postProcessing mode cannot be null");
         return this;
      }

      public Builder setArchiveDir(String dir) {
         this.archiveDir = (String)Preconditions.checkNotNull(dir, "dir cannot be null");
         Preconditions.checkArgument((new File(dir)).isAbsolute(), Utils.formatL("dir '{}' must be an absolute path", new Object[]{dir}));
         return this;
      }

      public Builder setArchiveRetention(long minutes) {
         return this.setArchiveRetention(minutes, TimeUnit.MINUTES);
      }

      Builder setArchiveRetention(long time, TimeUnit unit) {
         Preconditions.checkArgument(time >= 0L, "archive retention must be zero or greater");
         Preconditions.checkNotNull(unit, "archive retention unit cannot be null");
         this.archiveRetentionMillis = TimeUnit.MILLISECONDS.convert(time, unit);
         return this;
      }

      public Builder setErrorArchiveDir(String dir) {
         this.errorArchiveDir = (String)Preconditions.checkNotNull(dir, "edir cannot be null");
         Preconditions.checkArgument((new File(dir)).isAbsolute(), Utils.formatL("dir '{}' must be an absolute path", new Object[]{dir}));
         return this;
      }

      public Builder waitForPathAppearance(boolean waitForPathAppearance) {
         this.waitForPathAppearance = waitForPathAppearance;
         return this;
      }

      public Builder processSubdirectories(boolean processSubdirectories) {
         this.processSubdirectories = processSubdirectories;
         return this;
      }

      public Builder setUseLastModifiedTimestamp(boolean useLastModifiedTimestamp) {
         this.useLastModifiedTimestamp = useLastModifiedTimestamp;
         return this;
      }

      public Builder setFileProcessingDelay(int fileProcessingDelay) {
         this.fileProcessingDelay = fileProcessingDelay;
         return this;
      }

      public Builder setSpoolingPeriodSec(long spoolingPeriodSec) {
         this.spoolingPeriodSec = spoolingPeriodSec;
         return this;
      }

      public Builder setWrappedFileSystem(WrappedFileSystem fs) {
         this.fs = fs;
         return this;
      }

      public Builder setIgnoreTmpFiles(boolean ignoreTmpFiles) {
         this.ignoreTmpFiles = ignoreTmpFiles;
         return this;
      }

      protected void checkArguments() {
         Preconditions.checkArgument(this.context != null, "context not specified");
         Preconditions.checkArgument(this.spoolDir != null, "spool dir not specified");
         Preconditions.checkArgument(this.maxSpoolFiles > 0, "max spool files not specified");
         Preconditions.checkArgument(this.pattern != null, "file pattern not specified");
         if (this.postProcessing == DirectorySpooler.FilePostProcessing.ARCHIVE) {
            Preconditions.checkArgument(this.archiveDir != null, "archive dir not specified");
         }

      }

      public DirectorySpooler build() {
         this.checkArguments();
         return new DirectorySpooler(this.context, this.spoolDir, this.maxSpoolFiles, this.maxTotalSpoolFiles, this.pattern, this.pathMatcherMode, this.postProcessing, this.archiveDir, this.archiveRetentionMillis, this.errorArchiveDir, this.waitForPathAppearance, this.useLastModifiedTimestamp, this.processSubdirectories, this.fileProcessingDelay, this.spoolingPeriodSec, this.fs, this.ignoreTmpFiles);
      }
   }
}
