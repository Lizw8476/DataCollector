package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DirectoryPathCreationWatcher {
   private static final Logger LOGGER = LoggerFactory.getLogger(DirectoryPathCreationWatcher.class);
   private final Collection pathsWatched = Collections.synchronizedCollection(new TreeSet());
   private final ConcurrentLinkedQueue foundPathsQueue = new ConcurrentLinkedQueue();
   private final int scanIntervalSecs;
   private final Runnable finder;
   private ScheduledExecutorService executor = null;

   public DirectoryPathCreationWatcher(Collection paths, int scanIntervalSecs) {
      this.scanIntervalSecs = scanIntervalSecs;
      this.pathsWatched.addAll(paths);
      this.finder = new Runnable() {
         public void run() {
            synchronized(DirectoryPathCreationWatcher.this.pathsWatched) {
               Iterator dirPathIterator = DirectoryPathCreationWatcher.this.pathsWatched.iterator();

               while(dirPathIterator.hasNext()) {
                  Path dirPath = (Path)dirPathIterator.next();
                  if (Files.exists(dirPath, new LinkOption[0]) && Files.isDirectory(dirPath, new LinkOption[0])) {
                     DirectoryPathCreationWatcher.this.foundPathsQueue.offer(dirPath);
                     dirPathIterator.remove();
                     DirectoryPathCreationWatcher.LOGGER.debug("Found Path : {}", dirPath.toAbsolutePath().toString());
                  }
               }

            }
         }
      };
      if (scanIntervalSecs > 0) {
         this.executor = new SafeScheduledExecutorService(1, "Directory Creation Watcher");
         this.executor.scheduleWithFixedDelay(this.finder, 0L, (long)scanIntervalSecs, TimeUnit.SECONDS);
      }

   }

   public Set find() {
      if (this.scanIntervalSecs == 0) {
         this.finder.run();
      }

      Set foundPaths = new HashSet();

      Path detectedPath;
      while((detectedPath = (Path)this.foundPathsQueue.poll()) != null) {
         foundPaths.add(detectedPath);
      }

      if (this.pathsWatched.isEmpty()) {
         LOGGER.debug("All Directory Paths are found");
         this.close();
      }

      return foundPaths;
   }

   public void close() {
      if (this.executor != null) {
         LOGGER.debug("Directory Creation Watcher - Closing");
         this.executor.shutdownNow();
         this.executor = null;
      }

   }
}
