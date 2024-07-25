package com.streamsets.pipeline.stage.origin.hdfs.spooler;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.dirspooler.filesystem.PathMatcherMode;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFile;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFileSystem;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import com.streamsets.pipeline.lib.io.fileref.AbstractSpoolerFileRef;
import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.GlobFilter;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.PathFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsFileSystem implements WrappedFileSystem {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsFileSystem.class);
   protected final FileSystem fs;
   private final String filePattern;
   protected final boolean processSubdirectories;
   private PathFilter filter;

   public HdfsFileSystem(String filePattern, PathMatcherMode mode, boolean processSubdirectories, FileSystem fs) {
      this.filePattern = filePattern;
      this.processSubdirectories = processSubdirectories;
      this.fs = fs;

      try {
         if (mode == PathMatcherMode.GLOB) {
            this.filter = new GlobFilter(filePattern);
         } else {
            if (mode != PathMatcherMode.REGEX) {
               throw new IllegalArgumentException("Unrecognized Path Matcher Mode: " + mode.getLabel());
            }

            Pattern pattern = Pattern.compile(filePattern);
            this.filter = (path) -> {
               return pattern.matcher(path.toString()).matches();
            };
         }

      } catch (IOException var6) {
         throw new IllegalArgumentException("Can't create filter pattern: " + var6.toString(), var6);
      }
   }

   public boolean exists(WrappedFile filePath) {
      try {
         return this.fs.exists(new Path(filePath.getAbsolutePath()));
      } catch (IOException var3) {
         LOG.error("failed to open file: '{}'", filePath.getFileName(), var3);
         return false;
      }
   }

   public void delete(WrappedFile filePath) throws IOException {
      this.fs.delete(new Path(filePath.getAbsolutePath()), true);
   }

   public void move(WrappedFile filePath, WrappedFile destFilePath) throws IOException {
      this.fs.rename(new Path(filePath.getAbsolutePath()), new Path(destFilePath.getAbsolutePath()));
   }

   public long getLastModifiedTime(WrappedFile filePath) throws IOException {
      return this.fs.getFileStatus(new Path(filePath.getAbsolutePath())).getModificationTime();
   }

   public long getChangedTime(WrappedFile filePath) throws IOException {
      return 0L;
   }

   public boolean isDirectory(WrappedFile filePath) {
      try {
         return this.fs.isDirectory(new Path(filePath.getAbsolutePath()));
      } catch (IOException var3) {
         LOG.error("failed to open file: '{}'", filePath.getFileName(), var3);
         return false;
      }
   }

   public void addFiles(WrappedFile dirFile, final WrappedFile startingFile, final List toProcess, final boolean includeStartingFile, final boolean useLastModified, final int fileProcessingDelay) throws IOException {
      final long scanTime = System.currentTimeMillis();
      PathFilter pathFilter = new PathFilter() {
         public boolean accept(Path entry) {
            try {
               FileStatus fileStatus = HdfsFileSystem.this.fs.getFileStatus(entry);
               if (fileStatus.isDirectory()) {
                  return false;
               }

               if (!HdfsFileSystem.this.patternMatches(entry.getName())) {
                  return false;
               }

               HdfsFile hdfsFile = new HdfsFile(HdfsFileSystem.this.fs, entry);
               if (fileStatus.getModificationTime() < scanTime - (long)fileProcessingDelay) {
                  if (startingFile != null && !startingFile.toString().isEmpty()) {
                     int compares = HdfsFileSystem.this.compare(hdfsFile, startingFile, useLastModified);
                     if (includeStartingFile) {
                        if (compares >= 0) {
                           toProcess.add(hdfsFile);
                        }
                     } else if (compares > 0) {
                        toProcess.add(hdfsFile);
                     }
                  } else {
                     toProcess.add(hdfsFile);
                  }
               }
            } catch (IOException var5) {
               HdfsFileSystem.LOG.error("Failed to open file {}", entry.toString());
            }

            return false;
         }
      };
      this.fs.globStatus(new Path(dirFile.getAbsolutePath(), "*"), pathFilter);
   }

   public void archiveFiles(WrappedFile archiveDirPath, final List toProcess, final long timeThreshold) throws IOException {
      PathFilter pathFilter = new PathFilter() {
         public boolean accept(Path entry) {
            try {
               if (!HdfsFileSystem.this.patternMatches(entry.getName())) {
                  return false;
               }

               if (timeThreshold - HdfsFileSystem.this.fs.getFileStatus(entry).getModificationTime() > 0L) {
                  toProcess.add(new HdfsFile(HdfsFileSystem.this.fs, entry));
               }
            } catch (IOException var3) {
               HdfsFileSystem.LOG.debug("Failed to open file {}", entry.toString());
            }

            return false;
         }
      };
      Path path = new Path(archiveDirPath.getAbsolutePath(), "*");
      this.fs.globStatus(path, pathFilter);
      if (this.processSubdirectories) {
         this.fs.globStatus(new Path(path, "*"), pathFilter);
      }

   }

   public void addDirectory(WrappedFile dirPath, final List directories) throws IOException {
      PathFilter pathFilter = new PathFilter() {
         public boolean accept(Path entry) {
            try {
               FileStatus fileStatus = HdfsFileSystem.this.fs.getFileStatus(entry);
               if (fileStatus.isDirectory()) {
                  if (HdfsFileSystem.this.processSubdirectories) {
                     directories.add(new HdfsFile(HdfsFileSystem.this.fs, entry));
                     HdfsFileSystem.this.addDirectory(HdfsFileSystem.this.getFile(entry.toString()), directories);
                  }

                  return false;
               }
            } catch (IOException var3) {
               HdfsFileSystem.LOG.error("Failed to open file {}", entry.toString(), var3);
            }

            return false;
         }
      };
      this.fs.globStatus(new Path(dirPath.getAbsolutePath(), "*"), pathFilter);
      if (!directories.contains(dirPath)) {
         directories.add(dirPath);
      }

   }

   public WrappedFile getFile(String filePath) throws IOException {
      if (StringUtils.isEmpty(filePath)) {
         return new HdfsFile(this.fs, null);
      } else {
         Path path = new Path(filePath);
         return new HdfsFile(this.fs, path);
      }
   }

   public WrappedFile getFile(String dirPath, String filePath) throws IOException {
      if (this.isAbsolutePath(dirPath, filePath)) {
         return this.getFile(filePath);
      } else {
         if (filePath.startsWith(File.separator)) {
            filePath = filePath.replaceFirst(File.separator, "");
         }

         Path path = new Path(dirPath, filePath);
         return new HdfsFile(this.fs, path);
      }
   }

   private boolean isAbsolutePath(String dirPath, String filePath) {
      return filePath != null && filePath.startsWith(dirPath);
   }

   public void mkdirs(WrappedFile filePath) {
      try {
         boolean result = this.fs.mkdirs(new Path(filePath.getAbsolutePath()));
         if (!result) {
            LOG.error("Could not create directory '{}", filePath.getAbsolutePath());
         }
      } catch (IOException var3) {
         LOG.error("Could not create directory '{}'", filePath.getAbsolutePath(), var3);
      }

   }

   public boolean patternMatches(String fileName) {
      return this.filter.accept(new Path(fileName));
   }

   public void handleOldFiles(WrappedFile dirpath, final WrappedFile startingFile, final boolean useLastModified, final List toProcess) throws IOException {
      PathFilter pathFilter = new PathFilter() {
         public boolean accept(Path entry) {
            if (!HdfsFileSystem.this.patternMatches(entry.getName())) {
               HdfsFileSystem.LOG.debug("Ignoring old file '{}' that do not match the file name pattern '{}'", entry.getName(), HdfsFileSystem.this.filePattern);
               return false;
            } else if (startingFile == null) {
               return false;
            } else {
               if (HdfsFileSystem.this.compare(new HdfsFile(HdfsFileSystem.this.fs, entry), startingFile, useLastModified) < 0) {
                  toProcess.add(new HdfsFile(HdfsFileSystem.this.fs, entry));
               }

               return false;
            }
         }
      };
      Path path = new Path(dirpath.getAbsolutePath(), "*");
      this.fs.globStatus(path, pathFilter);
      if (this.processSubdirectories) {
         this.fs.globStatus(new Path(path, "*"), pathFilter);
      }

   }

   public int compare(WrappedFile path1, WrappedFile path2, boolean useLastModified) {
      try {
         if (path1 != null && path2 != null) {
            String filePath1 = path1.getAbsolutePath();
            String filePath2 = path2.getAbsolutePath();
            if (!useLastModified) {
               return path1.getAbsolutePath().compareTo(path2.getAbsolutePath());
            } else if (!filePath2.isEmpty() && this.fs.exists(new Path(filePath2))) {
               if (!filePath1.isEmpty() && this.fs.exists(new Path(filePath1))) {
                  long compares = this.getLastModifiedTime(path1) - this.getLastModifiedTime(path2);
                  if (compares != 0L) {
                     return (int)compares;
                  } else {
                     return path1.getAbsolutePath().compareTo(path2.getAbsolutePath());
                  }
               } else {
                  return 1;
               }
            } else {
               return 1;
            }
         } else {
            return 1;
         }
      } catch (IOException var8) {
         LOG.debug("Starting file may have already been archived.", var8);
         return 1;
      } catch (RuntimeException var9) {
         LOG.error("Error while comparing files", var9);
         throw var9;
      }
   }

   public Comparator getComparator(final boolean useLastModified) {
      return new Comparator<WrappedFile>() {
         public int compare(WrappedFile file1, WrappedFile file2) {
            if (useLastModified) {
               if (file2.toString().isEmpty()) {
                  return 1;
               }

               if (!HdfsFileSystem.this.exists(file1)) {
                  return 1;
               }

               long mtime1 = (Long)file1.getCustomMetadata().computeIfAbsent("mtime", (lambda) -> {
                  try {
                     return HdfsFileSystem.this.getLastModifiedTime(file1);
                  } catch (IOException var4) {
                     throw new StageException(Errors.HADOOPFS_63, new Object[]{(new Path(file1.getAbsolutePath())).toString(), var4});
                  }
               });
               long mtime2 = (Long)file2.getCustomMetadata().computeIfAbsent("mtime", (lambda) -> {
                  try {
                     return HdfsFileSystem.this.getLastModifiedTime(file2);
                  } catch (IOException var4) {
                     throw new StageException(Errors.HADOOPFS_63, new Object[]{(new Path(file2.getAbsolutePath())).toString(), var4});
                  }
               });
               int compares = Long.compare(mtime1, mtime2);
               if (compares != 0) {
                  return compares;
               }
            }

            return file1.getFileName().compareTo(file2.getFileName());
         }
      };
   }

   public boolean findDirectoryPathCreationWatcher(List spoolDirPath) {
      return true;
   }

   public AbstractSpoolerFileRef.Builder getFileRefBuilder() {
      return (new HdfsFileRef.Builder()).fileSystem(this.fs);
   }
}
