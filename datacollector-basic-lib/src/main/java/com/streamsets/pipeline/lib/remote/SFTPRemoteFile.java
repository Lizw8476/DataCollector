package com.streamsets.pipeline.lib.remote;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.schmizz.sshj.sftp.SFTPException;
import net.schmizz.sshj.sftp.Response.StatusCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SFTPRemoteFile extends RemoteFile {
   private static final Logger LOG = LoggerFactory.getLogger(SFTPRemoteFile.class);
   private final ChrootSFTPClient sftpClient;
   private String tempFilePath;

   public SFTPRemoteFile(String filePath, long lastModified, ChrootSFTPClient sftpClient, String configuredPrefix) {
      super(filePath, lastModified, configuredPrefix);
      this.sftpClient = sftpClient;
   }

   public boolean exists() throws IOException {
      return this.sftpClient.exists(this.getFilePath());
   }

   public InputStream createInputStream() throws IOException {
      return this.sftpClient.openForReading(this.getFilePath());
   }

   public OutputStream createOutputStream() throws IOException {
      Path p = Paths.get(this.getFilePath());
      this.tempFilePath = p.resolveSibling(this.getConfiguredPrefix() + p.getFileName().toString()).toString();
      return this.sftpClient.openForWriting(this.tempFilePath);
   }

   public void commitOutputStream() throws IOException {
      if (this.tempFilePath == null) {
         throw new IOException("Cannot commit " + this.getFilePath() + " - it must be written first");
      } else {
         if (!this.getConfiguredPrefix().isEmpty()) {
            this.sftpClient.rename(this.tempFilePath, this.getFilePath());
         }

      }
   }

   public boolean isReadable() throws IOException {
      try {
         InputStream ignored = this.createInputStream();

         boolean var7;
         try {
            LOG.trace("File is readable");
            var7 = true;
         } catch (Throwable var5) {
            if (ignored != null) {
               try {
                  ignored.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (ignored != null) {
            ignored.close();
         }

         return var7;
      } catch (IOException var6) {
         if (var6 instanceof SFTPException) {
            SFTPException ex = (SFTPException)var6;
            LOG.error(Utils.format("Error checking isReadable {}", new Object[]{ex.getStatusCode()}), ex);
            if (ex.getStatusCode() == StatusCode.PERMISSION_DENIED || ex.getStatusCode() == StatusCode.NO_SUCH_FILE) {
               return false;
            }
         }

         throw var6;
      }
   }
}
