package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GlobDirectoryStream implements DirectoryStream {
   private static final Logger LOG = LoggerFactory.getLogger(GlobDirectoryStream.class);
   private final AtomicInteger openCounter;
   private final DirectoryStream directoryStream;
   private final Iterator iterator;
   private DirectoryStream childDirectoryStream;

   public GlobDirectoryStream(Path basePath, Path globPath) throws IOException {
      this(basePath, globPath, new DirectoryStream.Filter<Path>() {
         public boolean accept(Path entry) throws IOException {
            return true;
         }
      }, new AtomicInteger());
   }

   public GlobDirectoryStream(Path basePath, Path globPath, DirectoryStream.Filter filter) throws IOException {
      this(basePath, globPath, filter, new AtomicInteger());
   }

   public int getOpenCounter() {
      return this.openCounter.get();
   }

   GlobDirectoryStream(Path basePath, Path globPath, final DirectoryStream.Filter filter, AtomicInteger openCounter) throws IOException {
      this.childDirectoryStream = null;
      Utils.checkNotNull(basePath, "basePath");
      Utils.checkNotNull(globPath, "globPath");
      Utils.checkNotNull(filter, "filter");
      LOG.trace("<init>(basePath={}, globPath={}", basePath, globPath);
      this.openCounter = openCounter;
      if (globPath.getNameCount() == 1) {
         final PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + globPath.getName(0).toString());
         DirectoryStream.Filter globFilter = new DirectoryStream.Filter<Path>() {
            public boolean accept(Path entry) throws IOException {
               return matcher.matches(entry.getFileName()) && filter.accept(entry);
            }
         };
         this.directoryStream = Files.newDirectoryStream(basePath, globFilter);
         openCounter.incrementAndGet();
         this.iterator = this.directoryStream.iterator();
      } else {
         String firstGlob = globPath.getName(0).toString();
         final PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + firstGlob);
         DirectoryStream.Filter globFilter = new DirectoryStream.Filter<Path>() {
            public boolean accept(Path entry) throws IOException {
               return matcher.matches(entry.getFileName());
            }
         };
         DirectoryStream baseDirectoryStream = Files.newDirectoryStream(basePath, globFilter);
         openCounter.incrementAndGet();
         String newGlobPathName = globPath.getName(1).toString();
         String[] children = new String[globPath.getNameCount() - 2];

         for(int i = 2; i < globPath.getNameCount(); ++i) {
            children[i - 2] = globPath.getName(i).toString();
         }

         Path newGlobPath = Paths.get(newGlobPathName, children);
         this.directoryStream = new GlobDirectoryStream(baseDirectoryStream, newGlobPath, filter, openCounter);
         openCounter.incrementAndGet();
         this.iterator = this.directoryStream.iterator();
      }

   }

   GlobDirectoryStream(DirectoryStream directoryStream, final Path globPath, final DirectoryStream.Filter filter, final AtomicInteger openCounter) throws IOException {
      this.childDirectoryStream = null;
      this.openCounter = openCounter;
      this.directoryStream = directoryStream;
      final Iterator dirIterator = directoryStream.iterator();
      this.iterator = new Iterator() {
         Iterator it = Collections.emptyIterator();

         public boolean hasNext() {
            try {
               while(!this.it.hasNext() && dirIterator.hasNext()) {
                  if (GlobDirectoryStream.this.childDirectoryStream != null) {
                     GlobDirectoryStream.this.childDirectoryStream.close();
                     GlobDirectoryStream.this.childDirectoryStream = null;
                     openCounter.decrementAndGet();
                  }

                  Path basePath = (Path)dirIterator.next();
                  if (Files.isDirectory(basePath, new LinkOption[0])) {
                     GlobDirectoryStream.this.childDirectoryStream = new GlobDirectoryStream(basePath, globPath, filter, openCounter);
                     openCounter.incrementAndGet();
                     this.it = GlobDirectoryStream.this.childDirectoryStream.iterator();
                  }
               }

               boolean hasNext = this.it.hasNext();
               if (!hasNext && GlobDirectoryStream.this.childDirectoryStream != null) {
                  GlobDirectoryStream.this.childDirectoryStream.close();
                  GlobDirectoryStream.this.childDirectoryStream = null;
                  openCounter.decrementAndGet();
               }

               return hasNext;
            } catch (IOException var2) {
               throw new RuntimeException(var2);
            }
         }

         public Path next() {
            Utils.checkState(this.hasNext(), "Iterator does not have more elements");
            return (Path)this.it.next();
         }

         public void remove() {
            throw new UnsupportedOperationException();
         }
      };
   }

   public Iterator iterator() {
      return this.iterator;
   }

   public void close() throws IOException {
      try {
         if (this.childDirectoryStream != null) {
            this.childDirectoryStream.close();
            this.childDirectoryStream = null;
            this.openCounter.decrementAndGet();
         }
      } finally {
         this.directoryStream.close();
         this.openCounter.decrementAndGet();
      }

   }
}
