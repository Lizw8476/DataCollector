package com.streamsets.pipeline.lib.remote;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.apache.commons.vfs2.FileNotFoundException;
import org.apache.commons.vfs2.FileObject;
import org.apache.commons.vfs2.FileSystemException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FTPRemoteFile extends RemoteFile {
   private static final Logger LOG = LoggerFactory.getLogger(FTPRemoteFile.class);
   private final FileObject fileObject;
   private FileObject tempFileObject;

   public FTPRemoteFile(String filePath, long lastModified, FileObject fileObject, String configuredPrefix) {
      super(filePath, lastModified, configuredPrefix);
      this.fileObject = fileObject;
   }

   public boolean exists() throws IOException {
      return this.fileObject.exists();
   }

   public InputStream createInputStream() throws FileSystemException {
      LOG.trace("Trying to open an input stream on {}", this.fileObject);
      InputStream inputStream = this.fileObject.getContent().getInputStream();
      LOG.trace("Opened an input stream on {}", this.fileObject);
      return inputStream;
   }

   public OutputStream createOutputStream() throws IOException {
      this.tempFileObject = this.fileObject.getParent().resolveFile(this.getConfiguredPrefix() + this.fileObject.getName().getBaseName());
      return this.tempFileObject.getContent().getOutputStream();
   }

   public void commitOutputStream() throws IOException {
      if (this.tempFileObject == null) {
         throw new IOException("Cannot commit " + this.getFilePath() + " - it must be written first");
      } else {
         if (!this.getConfiguredPrefix().isEmpty()) {
            this.tempFileObject.moveTo(this.fileObject);
         }

      }
   }

   public boolean isReadable() throws IOException {
      InputStream ignored = null;

      try {
         ignored = this.createInputStream();
         LOG.trace("File is readable");
      } catch (IOException var4) {
         LOG.error("Error reading file", var4);
         if (!(var4 instanceof FileNotFoundException)) {
            throw var4;
         }
      }

      if (ignored != null) {
         try {
            ignored.close();
         } catch (IOException var3) {
            LOG.debug("Failed to close an input stream while checking if we can read a file {}", this.fileObject, var3);
         }
      }

      return ignored != null;
   }
}
