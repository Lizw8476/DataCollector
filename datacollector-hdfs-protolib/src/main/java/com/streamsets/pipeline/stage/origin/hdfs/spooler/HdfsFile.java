package com.streamsets.pipeline.stage.origin.hdfs.spooler;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFile;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.permission.FsAction;
import org.apache.hadoop.fs.permission.FsPermission;

public class HdfsFile implements WrappedFile {
   public static final String PERMISSIONS = "permissions";
   private final Path filePath;
   private final FileSystem fs;
   private final Map customMetadata;

   public HdfsFile(FileSystem fs, Path filePath) {
      this.filePath = filePath;
      this.fs = fs;
      this.customMetadata = new HashMap();
   }

   public boolean isAbsolute() {
      return this.filePath.isAbsolute();
   }

   public String getFileName() {
      return this.filePath.getName();
   }

   public String getAbsolutePath() {
      return this.filePath == null ? "" : this.filePath.toUri().getPath();
   }

   public String getParent() {
      return this.filePath == null ? "" : this.filePath.getParent().toUri().getPath();
   }

   public long getSize() throws IOException {
      return this.fs.getFileStatus(this.filePath).getLen();
   }

   public InputStream getInputStream() throws IOException {
      return this.fs.open(this.filePath).getWrappedStream();
   }

   public Map getFileMetadata() {
      FileStatus file;
      try {
         file = this.fs.getFileStatus(this.filePath);
      } catch (IOException var4) {
         throw new StageException(Errors.HADOOPFS_63, new Object[]{this.filePath.toString(), var4});
      }

      Map metadata = new HashMap();
      metadata.put("filename", file.getPath().getName());
      metadata.put("file", file.getPath().toUri().getPath());
      metadata.put("mtime", file.getModificationTime());
      metadata.put("atime", file.getAccessTime());
      metadata.put("isDirectory", file.isDirectory());
      metadata.put("isSymbolicLink", file.isSymlink());
      metadata.put("size", file.getLen());
      metadata.put("owner", file.getOwner());
      metadata.put("group", file.getGroup());
      metadata.put("blockSize", file.getBlockSize());
      metadata.put("replication", file.getReplication());
      metadata.put("isEncrypted", file.isEncrypted());
      FsPermission permission = file.getPermission();
      if (permission != null) {
         metadata.put("permissions", permission.toString());
      }

      return metadata;
   }

   public Map getCustomMetadata() {
      return this.customMetadata;
   }

   public String toString() {
      return this.getAbsolutePath();
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         HdfsFile hdfsFile = (HdfsFile)o;
         return Objects.equals(this.filePath, hdfsFile.filePath);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.filePath});
   }

   public boolean canRead() throws IOException {
      return this.fs.getFileStatus(this.filePath).getPermission().getUserAction().implies(FsAction.READ);
   }
}
