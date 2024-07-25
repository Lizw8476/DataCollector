package com.streamsets.pipeline.lib.remote;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.jetbrains.annotations.NotNull;

public abstract class RemoteFile {
   private final String filePath;
   private final long lastModified;
   private final String configuredPrefix;

   protected RemoteFile(String filePath, long lastModified, String configuredPrefix) {
      this.filePath = filePath;
      this.lastModified = lastModified;
      this.configuredPrefix = configuredPrefix;
   }

   public String getFilePath() {
      return this.filePath;
   }

   public long getLastModified() {
      return this.lastModified;
   }

   public abstract boolean exists() throws IOException;

   public abstract InputStream createInputStream() throws IOException;

   public abstract OutputStream createOutputStream() throws IOException;

   public abstract void commitOutputStream() throws IOException;

   public abstract boolean isReadable() throws IOException;

   public static @NotNull String getAbsolutePathFileName(String remoteAddress, String fileName) {
      String address = remoteAddress.split("\\?")[0];
      address = address.replace(address.split("://")[0], "").replace("://", "");
      address = address.replace(address.split("/")[0], "");
      if (address.endsWith("/")) {
         address = address.substring(0, address.length() - 1);
      }

      if (address.startsWith("//")) {
         address = address.replaceFirst("//", "/");
      }

      return address.concat(fileName);
   }

   public String getConfiguredPrefix() {
      return this.configuredPrefix;
   }
}
