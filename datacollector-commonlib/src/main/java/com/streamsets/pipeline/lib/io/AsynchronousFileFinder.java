package com.streamsets.pipeline.lib.io;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AsynchronousFileFinder extends FileFinder {
   private static final Logger LOG = LoggerFactory.getLogger(AsynchronousFileFinder.class);
   private static final int MAX_QUEUE_SIZE = 1000;
   private static final int MAX_DRAIN_SIZE = 20;
   private final Path globPath;
   private final FileFinder fileFinder;
   private final BlockingQueue found;
   private final ScheduledExecutorService executor;
   private final boolean ownExecutor;
   private boolean firstFind;

   public AsynchronousFileFinder(Path globPath, int scanIntervalSec) {
      this(globPath, scanIntervalSec, null, FileFilterOption.FILTER_REGULAR_FILES_ONLY);
   }

   public AsynchronousFileFinder(final Path globPath, int scanIntervalSec, ScheduledExecutorService executor, FileFilterOption filterOption) {
      Utils.checkArgument(scanIntervalSec > 0, Utils.formatL("scanInterval must be greater than zero", new Object[]{scanIntervalSec}));
      this.globPath = globPath;
      this.fileFinder = new SynchronousFileFinder(globPath, filterOption);
      this.found = new LinkedBlockingDeque();
      this.executor = (ScheduledExecutorService)(executor != null ? executor : new SafeScheduledExecutorService(1, "FileFinder"));
      this.ownExecutor = executor == null;
      this.firstFind = true;
      Runnable finder = new Runnable() {
         public void run() {
            if (AsynchronousFileFinder.this.found.size() < 1000) {
               try {
                  Set newFiles = AsynchronousFileFinder.this.fileFinder.find();
                  AsynchronousFileFinder.LOG.debug("Found '{}' new files for '{}'", newFiles.size(), globPath);
                  AsynchronousFileFinder.this.found.addAll(newFiles);
               } catch (IOException var2) {
                  AsynchronousFileFinder.LOG.error("Error while finding files for '{}': {}", new Object[]{globPath, var2.toString(), var2});
               }
            } else {
               AsynchronousFileFinder.LOG.error("Found queue is full ('{}' files), skipping finding files for '{}'", 1000, globPath);
            }

         }
      };
      finder.run();
      this.executor.scheduleAtFixedRate(finder, (long)scanIntervalSec, (long)scanIntervalSec, TimeUnit.SECONDS);
      LOG.trace("<init>(globPath={}, scanInterval={})", globPath, scanIntervalSec);
   }

   public synchronized Set find() throws IOException {
      Set newFound = new HashSet();
      if (!this.found.isEmpty()) {
         if (this.firstFind) {
            this.firstFind = false;
            this.found.drainTo(newFound);
         } else {
            this.found.drainTo(newFound, 20);
         }
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace("Found '{}' new files for '{}'", newFound.size(), this.globPath);
      }

      return newFound;
   }

   public boolean forget(Path path) {
      if (LOG.isTraceEnabled()) {
         LOG.trace("Forgetting '{}' for '{}'", path, path);
      }

      return this.fileFinder.forget(path);
   }

   public void close() {
      LOG.debug("Closing");
      if (this.ownExecutor) {
         this.executor.shutdownNow();
      }

   }

   @VisibleForTesting
   ScheduledExecutorService getExecutor() {
      return this.executor;
   }
}
