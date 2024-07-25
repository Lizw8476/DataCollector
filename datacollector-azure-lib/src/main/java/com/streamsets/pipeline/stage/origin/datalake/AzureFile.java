package com.streamsets.pipeline.stage.origin.datalake;

import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFile;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.permission.FsAction;
import org.apache.hadoop.fs.permission.FsPermission;

public class AzureFile implements WrappedFile {
   public static final String PERMISSIONS = "permissions";
   private final Map customMetadata;
   private final FileStatus status;
   private final FileSystem fs;

   public AzureFile(FileSystem fs, FileStatus status) {
      this.status = status;
      this.fs = fs;
      this.customMetadata = this.getFileMetadata();
   }

   public boolean isAbsolute() {
      return this.status.getPath().isAbsolute();
   }

   public String getFileName() {
      return this.status.getPath().getName();
   }

   public String getAbsolutePath() {
      return this.status.getPath().toUri().getPath();
   }

   public String getParent() {
      return this.status.getPath().getParent().toUri().getPath();
   }

   public long getSize() {
      return this.status.getLen();
   }

   public InputStream getInputStream() throws IOException {
      return this.fs.open(this.status.getPath()).getWrappedStream();
   }

   public Map getFileMetadata() {
      Map metadata = new HashMap();
      metadata.put("filename", this.status.getPath().getName());
      metadata.put("file", this.status.getPath().toUri().getPath());
      metadata.put("mtime", this.status.getModificationTime());
      metadata.put("atime", this.status.getAccessTime());
      metadata.put("isDirectory", this.status.isDirectory());
      metadata.put("isSymbolicLink", this.status.isSymlink());
      metadata.put("size", this.status.getLen());
      metadata.put("owner", this.status.getOwner());
      metadata.put("group", this.status.getGroup());
      metadata.put("blockSize", this.status.getBlockSize());
      metadata.put("replication", this.status.getReplication());
      metadata.put("isEncrypted", this.status.isEncrypted());
      FsPermission permission = this.status.getPermission();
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
         AzureFile file = (AzureFile)o;
         return Objects.equals(this.status, file.status);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.status});
   }

   public boolean canRead() {
      return this.status.getPermission().getUserAction().implies(FsAction.READ);
   }
}
