package com.streamsets.pipeline.lib.dirspooler.filesystem;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class LocalFile implements WrappedFile {
   public static final String LAST_MODIFIED_TIMESTAMP_KEY = "lastModifiedTime";
   private final Map customMetadata;
   private final Path filePath;

   public LocalFile(Path filePath) throws IOException {
      this.filePath = filePath;
      this.customMetadata = this.getFileMetadata();
   }

   public boolean isAbsolute() {
      return this.filePath.isAbsolute();
   }

   public String getFileName() {
      return this.filePath.toString().equals("/") ? this.filePath.toString() : this.filePath.getFileName().toString();
   }

   public String getAbsolutePath() {
      return this.filePath.toAbsolutePath().toString();
   }

   public String getParent() {
      return this.filePath.getParent().toString();
   }

   public String toString() {
      return this.getAbsolutePath();
   }

   public InputStream getInputStream() throws IOException {
      File file = new File(this.filePath.toString());
      return new FileInputStream(file);
   }

   public Map getFileMetadata() throws IOException {
      ConcurrentHashMap metadata;
      if (this.filePath.toFile().exists()) {
         boolean isPosix = this.filePath.getFileSystem().supportedFileAttributeViews().contains("posix");
         metadata = new ConcurrentHashMap(Files.readAttributes(this.filePath, isPosix ? "posix:*" : "*"));
         metadata.put("filename", this.getFileName());
         metadata.put("file", this.filePath);
         if (isPosix && metadata.containsKey("permissions") && Set.class.isAssignableFrom(metadata.get("permissions").getClass())) {
            Set posixFilePermissions = (Set)metadata.get("permissions");
            metadata.put("permissions", PosixFilePermissions.toString(posixFilePermissions));
         }

         metadata.put("ctime", Files.getAttribute(this.filePath, "unix:ctime"));
      } else {
         metadata = new ConcurrentHashMap();
         metadata.put("ctime", 0L);
         metadata.put("mtime", 0L);
         metadata.put("lastModifiedTime", 0L);
      }

      return metadata;
   }

   public Map getCustomMetadata() {
      return this.customMetadata;
   }

   public long getSize() throws IOException {
      return Files.size(this.filePath);
   }

   public int hashCode() {
      return this.getAbsolutePath().hashCode();
   }

   public boolean equals(Object o) {
      if (o == null) {
         return false;
      } else if (o == this) {
         return true;
      } else {
         return !(o instanceof LocalFile) ? false : this.filePath.equals(Paths.get(((LocalFile)o).getAbsolutePath()));
      }
   }

   public boolean canRead() {
      return this.filePath.toFile().canRead();
   }
}
