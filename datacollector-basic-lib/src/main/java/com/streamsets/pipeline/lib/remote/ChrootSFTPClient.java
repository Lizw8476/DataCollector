package com.streamsets.pipeline.lib.remote;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import net.schmizz.sshj.sftp.FileAttributes;
import net.schmizz.sshj.sftp.FileMode;
import net.schmizz.sshj.sftp.OpenMode;
import net.schmizz.sshj.sftp.RemoteDirectory;
import net.schmizz.sshj.sftp.RemoteResourceFilter;
import net.schmizz.sshj.sftp.RemoteResourceInfo;
import net.schmizz.sshj.sftp.SFTPException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChrootSFTPClient implements Closeable {
   private static final Logger LOG = LoggerFactory.getLogger(ChrootSFTPClient.class);
   private final String root;
   private String archiveDir;
   private SFTPClientWrapper sftpClientWrapper;
   private final boolean disableReadAheadStream;
   private int bufferSizeReadAheadStream;

   public ChrootSFTPClient(SFTPClientWrapper sftpClientWrapper, String root, boolean rootRelativeToUserDir, boolean makeRoot, boolean disableReadAheadStream) throws IOException {
      this.sftpClientWrapper = sftpClientWrapper;
      if (rootRelativeToUserDir) {
         String userDir = this.sftpClientWrapper.canonicalize(".");
         root = Paths.get(userDir, root).toString();
      }

      if (this.sftpClientWrapper.statExistence(root) == null) {
         if (!makeRoot) {
            throw new SFTPException(root + " does not exist");
         }

         this.sftpClientWrapper.mkdirs(root);
      }

      this.root = root;
      this.disableReadAheadStream = disableReadAheadStream;
   }

   public void setSFTPClientWrapper(SFTPClientWrapper sftpClientWrapper) {
      this.sftpClientWrapper = sftpClientWrapper;
   }

   protected SFTPClientWrapper getSFTPClientWrapper() {
      return this.sftpClientWrapper;
   }

   private String prependRoot(String path) {
      return Paths.get(this.root, path).toString();
   }

   private String prependArchiveDir(String path) {
      return Paths.get(this.archiveDir, path).toString();
   }

   private String removeRoot(String path) {
      return "/" + Paths.get(this.root).relativize(Paths.get(path)).toString();
   }

   public List ls() throws IOException {
      return this.ls("/", null);
   }

   public List ls(String path) throws IOException {
      return this.ls(path, null);
   }

   public List ls(RemoteResourceFilter filter) throws IOException {
      return this.ls("/", filter);
   }

   public List ls(String path, RemoteResourceFilter filter) throws IOException {
      int i = 0;

      while(i < RemoteConnector.selfRecoveryTries - 1) {
         try {
            LOG.debug(String.format("Doing ls attempt %d out of %d from root folder %s, path %s and filter %s", i + 1, RemoteConnector.selfRecoveryTries, this.root, path, filter == null ? "<none>" : filter.toString()));
            return this.doLs(path, filter);
         } catch (IOException var7) {
            LOG.error(String.format("Failed to do ls (%d out of %d) from root folder %s, path %s and filter %s", i + 1, RemoteConnector.selfRecoveryTries, this.root, path, filter == null ? "<none>" : filter.toString()), var7);

            try {
               int wait = (i + 1) * 5000;
               LOG.debug(String.format("Waiting %d milliseconds for next ls attempt...", wait));
               Thread.sleep((long)wait);
            } catch (InterruptedException var6) {
            }

            ++i;
         }
      }

      LOG.debug(String.format("Doing last ls attempt from root folder %s, path %s and filter %s", this.root, path, filter == null ? "<none>" : filter.toString()));
      return this.doLs(path, filter);
   }

   private List doLs(String path, RemoteResourceFilter filter) throws IOException {
      RemoteDirectory dir = null;

      try {
         dir = this.sftpClientWrapper.getSFTPEngine().openDir(this.prependRoot(path));
      } catch (Exception var11) {
         throw new IOException(var11);
      }

      try {
         List dirScan = dir.scan(filter);
         List results = new ArrayList(dirScan.size());
         Iterator var6 = dirScan.iterator();

         while(var6.hasNext()) {
            RemoteResourceInfo remoteResourceInfo = (RemoteResourceInfo)var6.next();
            results.add(new SimplifiedRemoteResourceInfo(this.removeRoot(remoteResourceInfo.getPath()), remoteResourceInfo.getAttributes().getMtime(), remoteResourceInfo.getAttributes().getType()));
         }

         return results;
      } finally {
         dir.close();
      }
   }

   public InputStream openForReading(String path) throws IOException {
      net.schmizz.sshj.sftp.RemoteFile remoteFile = this.sftpClientWrapper.open(this.prependRoot(path));
      return this.disableReadAheadStream ? SFTPStreamFactory.createInputStream(remoteFile) : SFTPStreamFactory.createReadAheadInputStream(remoteFile, this.bufferSizeReadAheadStream);
   }

   public OutputStream openForWriting(String path) throws IOException {
      String toPath = this.prependRoot(path);
      String toDir = Paths.get(toPath).getParent().toString();
      this.sftpClientWrapper.mkdirs(toDir);
      net.schmizz.sshj.sftp.RemoteFile remoteFile = this.sftpClientWrapper.open(toPath, EnumSet.of(OpenMode.WRITE, OpenMode.CREAT, OpenMode.TRUNC), FileAttributes.EMPTY);
      return SFTPStreamFactory.createOutputStream(remoteFile);
   }

   public FileAttributes stat(String path) throws IOException {
      return this.sftpClientWrapper.stat(this.prependRoot(path));
   }

   public boolean exists(String path) throws IOException {
      return this.sftpClientWrapper.statExistence(this.prependRoot(path)) != null;
   }

   public void delete(String path) throws IOException {
      this.sftpClientWrapper.rm(this.prependRoot(path));
   }

   public void setArchiveDir(String archiveDir, boolean archiveDirRelativeToUserDir) throws IOException {
      if (archiveDir != null && archiveDirRelativeToUserDir) {
         String userDir = this.sftpClientWrapper.canonicalize(".");
         archiveDir = Paths.get(userDir, archiveDir).toString();
      }

      this.archiveDir = archiveDir;
   }

   public String archive(String path) throws IOException {
      if (this.archiveDir == null) {
         throw new IOException("No archive directory defined - cannot archive");
      } else {
         String fromPath = this.prependRoot(path);
         String toPath = this.prependArchiveDir(path);
         this.renameInternal(fromPath, toPath, false);
         return toPath;
      }
   }

   public void rename(String fromPath, String toPath) throws IOException {
      fromPath = this.prependRoot(fromPath);
      toPath = this.prependRoot(toPath);
      this.renameInternal(fromPath, toPath, true);
   }

   public boolean rename(String fromPath, String toPath, boolean overwriteFile) throws IOException {
      fromPath = this.prependRoot(fromPath);
      toPath = this.prependRoot(toPath);
      if (!overwriteFile && this.sftpClientWrapper.statExistence(toPath) != null) {
         return false;
      } else {
         this.renameInternal(fromPath, toPath, true);
         return true;
      }
   }

   private void renameInternal(String fromPath, String toPath, boolean deleteExists) throws IOException {
      String toDir = Paths.get(toPath).getParent().toString();
      this.sftpClientWrapper.mkdirs(toDir);
      if (deleteExists && this.sftpClientWrapper.statExistence(toPath) != null) {
         this.sftpClientWrapper.rm(toPath);
         LOG.debug(String.format("Deleting file path %s as it already exists", toPath));
      }

      this.sftpClientWrapper.rename(fromPath, toPath);
   }

   public void close() throws IOException {
      this.sftpClientWrapper.close();
   }

   public int getBufferSizeReadAheadStream() {
      return this.bufferSizeReadAheadStream;
   }

   public void setBufferSizeReadAheadStream(int bufferSizeReadAheadStream) {
      this.bufferSizeReadAheadStream = bufferSizeReadAheadStream;
   }

   public static class SimplifiedRemoteResourceInfo {
      private String path;
      private long modifiedTime;
      private FileMode.Type type;

      public SimplifiedRemoteResourceInfo(String path, long modifiedTime, FileMode.Type type) {
         this.path = path;
         this.modifiedTime = modifiedTime;
         this.type = type;
      }

      public String getPath() {
         return this.path;
      }

      public long getModifiedTime() {
         return this.modifiedTime;
      }

      public FileMode.Type getType() {
         return this.type;
      }
   }
}
