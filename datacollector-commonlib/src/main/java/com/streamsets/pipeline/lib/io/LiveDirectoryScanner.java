package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LiveDirectoryScanner {
   private static final Logger LOG = LoggerFactory.getLogger(LiveDirectoryScanner.class);
   private final Path firstFile;
   private final String liveFileName;
   private final File dir;
   private final PathMatcher fileMatcher;
   private final RollMode rollMode;
   private final Comparator pathComparator;

   public LiveDirectoryScanner(String dirName, String firstFileName, RollMode rollMode) throws IOException {
      Utils.checkNotNull(dirName, "dirName");
      Utils.checkArgument(!dirName.isEmpty(), "dirName cannot be empty");
      Utils.checkNotNull(rollMode, "rollMode");
      this.dir = new File(dirName);
      if (!this.dir.exists()) {
         throw new IOException(Utils.format("Directory path '{}' does not exist", new Object[]{this.dir.getAbsolutePath()}));
      } else if (!this.dir.isDirectory()) {
         throw new IOException(Utils.format("Directory path '{}' is not a directory", new Object[]{this.dir.getAbsolutePath()}));
      } else {
         this.rollMode = rollMode;
         this.liveFileName = rollMode.getLiveFileName();
         Utils.checkArgument(this.rollMode.isFirstAcceptable(firstFileName), Utils.formatL("firstFileName '{}' is not an acceptable file name", new Object[]{firstFileName}));
         this.firstFile = firstFileName != null && !firstFileName.isEmpty() ? (new File(this.dir, firstFileName)).toPath() : null;
         this.pathComparator = this.rollMode.getComparator();
         this.fileMatcher = FileSystems.getDefault().getPathMatcher(this.rollMode.getPattern());
      }
   }

   public LiveFile scan(LiveFile current) throws IOException {
      try {
         return this.scanInternal(current);
      } catch (NoSuchFileException var3) {
         ThreadUtil.sleep(50L);
         return this.scanInternal(current);
      }
   }

   public long getPendingFiles(LiveFile current) throws IOException {
      return current != null && !this.rollMode.isCurrentAcceptable(current.getPath().getFileName().toString()) ? 0L : (long)this.findToBeProcessedMatchingFiles(current != null ? current.refresh() : null).size();
   }

   private LiveFile scanInternal(LiveFile current) throws IOException {
      Utils.checkArgument(current == null || this.rollMode.isCurrentAcceptable(current.getPath().getFileName().toString()), Utils.formatL("Current file '{}' is not acceptable for live file '{}' using '{}'", new Object[]{current, this.liveFileName, this.rollMode}));
      List matchingFiles = this.findToBeProcessedMatchingFiles(current);
      LOG.debug("Scanned '{}' matching files", matchingFiles.size());
      if (matchingFiles.size() > 0) {
         Collections.sort(matchingFiles, this.pathComparator);
         current = new LiveFile((Path)matchingFiles.get(0));
      } else {
         try {
            if (this.liveFileName != null) {
               current = new LiveFile((new File(this.dir, this.liveFileName)).toPath());
            } else {
               current = null;
            }
         } catch (NoSuchFileException var4) {
            current = null;
         }
      }

      LOG.debug("Scan selected '{}' ", current);
      return current;
   }

   private List findToBeProcessedMatchingFiles(LiveFile current) throws IOException {
      FileFilter filter;
      if (current == null) {
         filter = new FileFilter(this.firstFile, true, this.pathComparator);
      } else {
         filter = new FileFilter(current.getPath(), false, this.pathComparator);
      }

      List matchingFiles = new ArrayList();
      DirectoryStream matches = Files.newDirectoryStream(this.dir.toPath(), filter);

      try {
         Iterator var5 = matches.iterator();

         while(var5.hasNext()) {
            Path file = (Path)var5.next();
            matchingFiles.add(file);
         }
      } catch (Throwable var8) {
         if (matches != null) {
            try {
               matches.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (matches != null) {
         matches.close();
      }

      return matchingFiles;
   }

   private class FileFilter implements DirectoryStream.Filter<Path> {
      private final Path firstFile;
      private final boolean includeFirstFileName;
      private final Comparator comparator;

      public FileFilter(Path firstFile, boolean includeFirstFileName, Comparator comparator) {
         this.firstFile = firstFile;
         this.includeFirstFileName = includeFirstFileName;
         this.comparator = comparator;
      }

      public boolean accept(Path entry) throws IOException {
         boolean accept = false;
         if (LiveDirectoryScanner.this.fileMatcher.matches(entry.getFileName()) && Files.isRegularFile(entry, new LinkOption[0])) {
            if (this.firstFile == null) {
               accept = true;
            } else {
               int compares = this.comparator.compare(entry, this.firstFile);
               accept = compares == 0 && this.includeFirstFileName || compares > 0;
            }
         }

         return accept;
      }
   }
}
