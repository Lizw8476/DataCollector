package com.streamsets.pipeline.stage.origin.datalake;

import com.streamsets.pipeline.lib.dirspooler.filesystem.PathMatcherMode;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFile;
import com.streamsets.pipeline.stage.origin.hdfs.spooler.HdfsFileSystem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.RemoteIterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureHdfsFileSystem extends HdfsFileSystem {
   private static final Logger LOG = LoggerFactory.getLogger(AzureHdfsFileSystem.class);

   public AzureHdfsFileSystem(String filePattern, PathMatcherMode mode, boolean processSubdirectories, FileSystem fs) {
      super(filePattern, mode, processSubdirectories, fs);
   }

   private List expandGlobPattern(WrappedFile path, boolean includeFiles, boolean includeDirs) {
      List result = new ArrayList();

      try {
         FileStatus[] stats = this.fs.globStatus(new Path(path.getAbsolutePath()));
         FileStatus[] var6 = stats;
         int var7 = stats.length;

         for(int var8 = 0; var8 < var7; ++var8) {
            FileStatus stat = var6[var8];
            if (includeFiles && stat.isFile() || includeDirs && stat.isDirectory()) {
               result.add(stat);
            }
         }
      } catch (IOException var10) {
         LOG.error("Failed to expand potential glob pattern '{}'", path.toString(), var10);
      }

      return result;
   }

   public List walkDirectory(WrappedFile dirPath, WrappedFile startingFile, boolean includeStartingFile, boolean useLastModified) {
      Set filesSet = new HashSet();
      List dirs = this.expandGlobPattern(dirPath, false, true);
      long scanTime = System.currentTimeMillis();
      Iterator var9 = dirs.iterator();

      label58:
      while(var9.hasNext()) {
         FileStatus dirStatus = (FileStatus)var9.next();

         try {
            RemoteIterator iter = this.fs.listFiles(dirStatus.getPath(), this.processSubdirectories);

            while(true) {
               while(true) {
                  AzureFile file;
                  long modificationTime;
                  do {
                     FileStatus fileStatus;
                     do {
                        do {
                           if (!iter.hasNext()) {
                              continue label58;
                           }

                           fileStatus = (FileStatus)iter.next();
                           LOG.trace("walkDirectory: {}", fileStatus.getPath());
                        } while(fileStatus.isDirectory());
                     } while(!this.patternMatches(fileStatus.getPath().getName()));

                     file = new AzureFile(this.fs, fileStatus);
                     modificationTime = fileStatus.getModificationTime();
                  } while(modificationTime >= scanTime);

                  if (startingFile != null && !startingFile.toString().isEmpty()) {
                     int compares = this.compare(file, startingFile, useLastModified);
                     if (includeStartingFile) {
                        if (compares >= 0) {
                           filesSet.add(file);
                        }
                     } else if (compares > 0) {
                        filesSet.add(file);
                     }
                  } else {
                     filesSet.add(file);
                  }
               }
            }
         } catch (IOException var17) {
            LOG.error("Failed to list files in '{}'", dirStatus.getPath().toString(), var17);
         }
      }

      return new ArrayList(filesSet);
   }

   public long getLastModifiedTime(WrappedFile file) throws IOException {
      Map metadata = file.getCustomMetadata();
      return metadata != null && metadata.containsKey("mtime") ? (Long)metadata.get("mtime") : this.fs.getFileStatus(new Path(file.getAbsolutePath())).getModificationTime();
   }

   public Comparator getComparator(boolean useLastModified) {
      return (file1, file2) -> {
         String filePath1 = file1.getAbsolutePath();
         String filePath2 = file2.getAbsolutePath();
         if (useLastModified) {
            if (filePath1.isEmpty() || filePath2.isEmpty()) {
               return 1;
            }

            try {
               long mtime1 = this.getLastModifiedTime(file1);
               long mtime2 = this.getLastModifiedTime(file2);
               int compares = Long.compare(mtime1, mtime2);
               if (compares != 0) {
                  return compares;
               }
            } catch (IOException var11) {
               LOG.error("Could not sort files due to IO Exception", var11);
               throw new RuntimeException(var11);
            }
         }

         return filePath1.compareTo(filePath2);
      };
   }

   public int compare(WrappedFile path1, WrappedFile path2, boolean useLastModified) {
      if (path1 != null && path2 != null) {
         String filePath1 = path1.getAbsolutePath();
         String filePath2 = path2.getAbsolutePath();
         if (useLastModified) {
            if (filePath1.isEmpty() || filePath2.isEmpty()) {
               return 1;
            }

            try {
               long mtime1 = this.getLastModifiedTime(path1);
               long mtime2 = this.getLastModifiedTime(path2);
               int compares = Long.compare(mtime1, mtime2);
               if (compares != 0) {
                  return compares;
               }
            } catch (IOException var11) {
               LOG.debug("Starting file may have already been archived.", var11);
               return 1;
            } catch (RuntimeException var12) {
               LOG.error("Error while comparing files", var12);
               throw var12;
            }
         }

         return filePath1.compareTo(filePath2);
      } else {
         return 1;
      }
   }

   public boolean isDirectory(WrappedFile file) {
      Map metadata = file.getCustomMetadata();
      if (metadata != null && metadata.containsKey("isDirectory")) {
         return (Boolean)metadata.get("isDirectory");
      } else {
         try {
            return this.fs.isDirectory(new Path(file.getAbsolutePath()));
         } catch (IOException var4) {
            LOG.error("failed to open file: '{}'", file.getFileName(), var4);
            return false;
         }
      }
   }
}
