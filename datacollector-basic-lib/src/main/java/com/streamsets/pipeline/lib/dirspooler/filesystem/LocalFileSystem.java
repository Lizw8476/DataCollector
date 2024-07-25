package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.lib.io.DirectoryPathCreationWatcher;
import com.streamsets.pipeline.lib.io.fileref.AbstractSpoolerFileRef;
import com.streamsets.pipeline.lib.io.fileref.LocalFileRef;
import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.sql.Date;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocalFileSystem implements WrappedFileSystem {
   private static final Logger LOG = LoggerFactory.getLogger(LocalFileSystem.class);
   public static final String PERMISSIONS = "permissions";
   private final FileSystem fs = FileSystems.getDefault();
   private PathMatcher matcher;

   public LocalFileSystem(String filePattern, PathMatcherMode mode) {
      if (mode == PathMatcherMode.GLOB) {
         this.matcher = this.fs.getPathMatcher("glob:" + filePattern);
      } else {
         if (mode != PathMatcherMode.REGEX) {
            throw new IllegalArgumentException("Unrecognized Path Matcher Mode: " + mode.getLabel());
         }

         this.matcher = this.fs.getPathMatcher("regex:" + filePattern);
      }

   }

   public boolean exists(WrappedFile filePath) {
      return filePath == null ? false : Files.exists(Paths.get(filePath.getAbsolutePath()), new LinkOption[0]);
   }

   public void delete(WrappedFile filePath) throws IOException {
      if (filePath != null) {
         Files.delete(Paths.get(filePath.getAbsolutePath()));
      }
   }

   public void move(WrappedFile filePath, WrappedFile destFilePath) throws IOException {
      Files.move(Paths.get(filePath.getAbsolutePath()), Paths.get(destFilePath.getAbsolutePath()));
   }

   private long getFileTimeProperty(WrappedFile filePath, String propertyKey) {
      long result = -1L;
      if (filePath != null) {
         Map fileMetadata = filePath.getCustomMetadata();
         if (fileMetadata.containsKey(propertyKey)) {
            Object time = fileMetadata.get(propertyKey);
            if (time instanceof FileTime) {
               result = ((FileTime)time).toMillis();
            } else if (time instanceof Long) {
               result = (Long)time;
            } else if (time instanceof Integer) {
               result = ((Integer)time).longValue();
            } else {
               result = Date.valueOf((String)time).getTime();
            }
         }

         if (propertyKey.equals("lastModifiedTime") || propertyKey.equals("mtime") || propertyKey.equals("unix:mtime") || propertyKey.equals("ctime") || propertyKey.equals("unix:ctime")) {
            File file = new File(filePath.getAbsolutePath());
            if (file.exists()) {
               result = file.lastModified();
            }
         }
      }

      return result;
   }

   public long getLastModifiedTime(WrappedFile filePath) throws IOException {
      long lastModified_01 = this.getFileTimeProperty(filePath, "lastModifiedTime");
      long lastModified_02 = (new File(filePath.getAbsolutePath())).lastModified();
      return Math.max(lastModified_01, lastModified_02);
   }

   public long getChangedTime(WrappedFile filePath) throws IOException {
      return this.getFileTimeProperty(filePath, "ctime");
   }

   private long getLastModifiedTime(Path filePath) throws IOException {
      long lastModified_01 = filePath.toFile().lastModified();
      long lastModified_02 = Files.getLastModifiedTime(filePath).toMillis();
      return Math.max(lastModified_01, lastModified_02);
   }

   private long getChangedTime(Path filePath) throws IOException {
      return ((FileTime)Files.getAttribute(filePath, "unix:ctime")).toMillis();
   }

   public boolean isDirectory(WrappedFile filePath) {
      return filePath == null ? false : Files.isDirectory(Paths.get(filePath.getAbsolutePath()), new LinkOption[0]);
   }

   public void addFiles(WrappedFile dirFile, WrappedFile startingFile, List toProcess, boolean includeStartingFile, boolean useLastModified, int fileProcessingDelay) throws IOException {
      long scanTime = System.currentTimeMillis();
      DirectoryStream.Filter<Path> filter = (entry) -> {
         boolean accept = false;
         if (entry != null) {
            try {
               long mtime = this.getLastModifiedTime(entry);
               long ctime = this.getChangedTime(entry);
               long time = Math.max(mtime, ctime);
               if (this.patternMatches(entry.getFileName().toString()) && time < scanTime - (long)fileProcessingDelay) {
                  if (startingFile != null && !startingFile.toString().isEmpty()) {
                     int compares = this.compare(this.getFile(entry.toString()), startingFile, useLastModified);
                     accept = compares == 0 && includeStartingFile || compares > 0;
                  } else {
                     accept = true;
                  }
               }
            } catch (NoSuchFileException var16) {
               LOG.warn("File might have been deleted or archived when searching for new files: {}", var16.getMessage());
            }
         }

         return accept;
      };
      DirectoryStream matchingFile = Files.newDirectoryStream(Paths.get(dirFile.getAbsolutePath()), filter);

      try {
         Iterator var11 = matchingFile.iterator();

         while(var11.hasNext()) {
            Path file = (Path)var11.next();

            try {
               toProcess.add(this.getFile(file.toString()));
            } catch (NoSuchFileException var15) {
               LOG.warn("File might have been deleted or archived when creating wrapper for possible new file to be processed.", var15);
            }
         }
      } catch (Throwable var16) {
         if (matchingFile != null) {
            try {
               matchingFile.close();
            } catch (Throwable var14) {
               var16.addSuppressed(var14);
            }
         }

         throw var16;
      }

      if (matchingFile != null) {
         matchingFile.close();
      }

   }

   public void archiveFiles(WrappedFile archiveDirPath, final List toProcess, final long timeThreshold) throws IOException {
      EnumSet opts = EnumSet.noneOf(FileVisitOption.class);
      Files.walkFileTree(Paths.get(archiveDirPath.getAbsolutePath()), opts, Integer.MAX_VALUE, new SimpleFileVisitor() {
         public FileVisitResult visitFile(Path entry, BasicFileAttributes attributes) throws IOException {
            if (LocalFileSystem.this.matcher.matches(entry.getFileName()) && timeThreshold - LocalFileSystem.this.getLastModifiedTime(LocalFileSystem.this.getFile(entry.toString())) > 0L) {
               toProcess.add(LocalFileSystem.this.getFile(entry.toString()));
            }

            return FileVisitResult.CONTINUE;
         }
      });
   }

   public void addDirectory(WrappedFile dirPath, final List directories) throws Exception {
      EnumSet opts = EnumSet.noneOf(FileVisitOption.class);
      Files.walkFileTree(Paths.get(dirPath.getAbsolutePath()), opts, Integer.MAX_VALUE, new SimpleFileVisitor() {
         public FileVisitResult preVisitDirectory(Path dirPath, BasicFileAttributes attributes) throws IOException {
            directories.add(LocalFileSystem.this.getFile(dirPath.toString()));
            return FileVisitResult.CONTINUE;
         }
      });
   }

   public WrappedFile getFile(String filePath) throws IOException {
      Path path = Paths.get(filePath);
      return new LocalFile(path);
   }

   public WrappedFile getFile(String dirPath, String filePath) throws IOException {
      if (this.isAbsolutePath(dirPath, filePath)) {
         return this.getFile(filePath);
      } else {
         Path path = Paths.get(dirPath, filePath);
         return new LocalFile(path);
      }
   }

   private boolean isAbsolutePath(String dirPath, String filePath) {
      return filePath != null && filePath.startsWith(dirPath);
   }

   public void mkdirs(WrappedFile filePath) throws IOException {
      Files.createDirectories(Paths.get(filePath.getAbsolutePath()));
   }

   public boolean patternMatches(String fileName) {
      return this.matcher.matches(Paths.get(fileName));
   }

   public void handleOldFiles(WrappedFile dirpath, final WrappedFile startingFile, final boolean useLastModified, final List toProcess) throws IOException {
      EnumSet opts = EnumSet.noneOf(FileVisitOption.class);
      Files.walkFileTree(Paths.get(dirpath.getAbsolutePath()), opts, Integer.MAX_VALUE, new SimpleFileVisitor() {
         public FileVisitResult visitFile(Path dirPath, BasicFileAttributes attributes) throws IOException {
            if (LocalFileSystem.this.compare(LocalFileSystem.this.getFile(dirPath.toString()), startingFile, useLastModified) < 0) {
               toProcess.add(LocalFileSystem.this.getFile(dirPath.toString()));
            }

            return FileVisitResult.CONTINUE;
         }
      });
   }

   public int compare(WrappedFile path1, WrappedFile path2, boolean useLastModified) {
      try {
         return this.getComparator(useLastModified).compare(path1, path2);
      } catch (RuntimeException var6) {
         Throwable cause = var6.getCause();
         if (cause != null && cause instanceof NoSuchFileException) {
            LOG.warn("Starting file may have already been archived.", cause);
         }

         LOG.warn("Error while comparing files", var6);
         throw var6;
      }
   }

   public Comparator<WrappedFile> getComparator(boolean useLastModified) {
      return (file1, file2) -> {
         try {
            if (file1 != null && file1.getCustomMetadata() != null && file1.getAbsolutePath() != null && file2 != null && file2.getCustomMetadata() != null && file2.getAbsolutePath() != null) {
               if (useLastModified) {
                  if (file2.toString().isEmpty()) {
                     return 1;
                  }

                  long time1 = Math.max(this.getLastModifiedTime(file1), this.getChangedTime(file1));
                  long time2 = Math.max(this.getLastModifiedTime(file2), this.getChangedTime(file2));
                  int compares = Long.compare(time1, time2);
                  if (compares != 0) {
                     return compares;
                  }
               }

               return file1.getAbsolutePath().compareTo(file2.getAbsolutePath());
            } else {
               throw new RuntimeException("File null value passed.");
            }
         } catch (NoSuchFileException var9) {
            throw new RuntimeException(var9);
         } catch (IOException var10) {
            LOG.warn("Could not sort files due to IO Exception", var10);
            throw new RuntimeException(var10);
         }
      };
   }

   public boolean findDirectoryPathCreationWatcher(List spoolDirPath) {
      List files = new ArrayList();
      Iterator var3 = spoolDirPath.iterator();

      while(var3.hasNext()) {
         WrappedFile wrappedFile = (WrappedFile)var3.next();
         files.add(Paths.get(wrappedFile.getAbsolutePath()));
      }

      DirectoryPathCreationWatcher watcher = new DirectoryPathCreationWatcher(files, 0);
      return !watcher.find().isEmpty();
   }

   public AbstractSpoolerFileRef.Builder getFileRefBuilder() {
      return new LocalFileRef.Builder();
   }
}
