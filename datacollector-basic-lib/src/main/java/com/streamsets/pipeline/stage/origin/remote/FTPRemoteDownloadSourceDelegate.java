package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.lib.remote.FTPRemoteConnector;
import com.streamsets.pipeline.lib.remote.FTPRemoteFile;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import javax.ws.rs.core.UriBuilder;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPCmd;
import org.apache.commons.net.ftp.FTPFile;
import org.apache.commons.vfs2.FileObject;
import org.apache.commons.vfs2.FileSystemException;
import org.apache.commons.vfs2.FileSystemOptions;
import org.apache.commons.vfs2.FileType;
import org.apache.commons.vfs2.VFS;
import org.apache.commons.vfs2.provider.ftp.FTPClientWrapper;
import org.apache.commons.vfs2.provider.ftp.FtpClient;
import org.apache.commons.vfs2.provider.ftp.FtpFileSystem;
import org.apache.commons.vfs2.provider.ftp.FtpFileSystemConfigBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class FTPRemoteDownloadSourceDelegate extends FTPRemoteConnector implements RemoteDownloadSourceDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(FTPRemoteDownloadSourceDelegate.class);
   private final RemoteDownloadConfigBean conf;
   private URI archiveURI;
   private FileSystemOptions archiveOptions;
   private Method getFtpClient;
   private boolean supportsMDTM;

   FTPRemoteDownloadSourceDelegate(RemoteDownloadConfigBean conf) {
      super(conf.remoteConfig);
      this.conf = conf;
   }

   public void initAndConnect(List issues, Source.Context context, URI remoteURI, String archiveDir) {
      super.initAndConnect(issues, context, remoteURI, Groups.REMOTE, Groups.CREDENTIALS);
      if (issues.isEmpty()) {
         this.setupModTime();
         if (archiveDir != null) {
            this.archiveURI = UriBuilder.fromUri(remoteURI).replacePath(archiveDir).build(new Object[0]);
            this.archiveOptions = (FileSystemOptions)this.options.clone();
            FtpFileSystemConfigBuilder.getInstance().setUserDirIsRoot(this.archiveOptions, this.conf.archiveDirUserDirIsRoot);
         }
      }

   }

   public Offset createOffset(String file) throws IOException {
      FileObject fileObject = this.resolveChild(file);
      return new Offset(this.relativizeToRoot(fileObject.getName().getPath()), this.getModTime(fileObject), "0");
   }

   public long populateMetadata(String remotePath, Map metadata) throws IOException {
      FileObject fileObject = this.resolveChild(remotePath);
      long size = fileObject.getContent().getSize();
      metadata.put("size", size);
      metadata.put("mtime", this.getModTime(fileObject));
      metadata.put("contentType", fileObject.getContent().getContentInfo().getContentType());
      metadata.put("contentEncoding", fileObject.getContent().getContentInfo().getContentEncoding());
      return size;
   }

   public void queueFiles(FileQueueChecker fqc, NavigableSet fileQueue, FileFilter fileFilter) throws IOException {
      this.verifyAndReconnect();
      FileObject[] theFiles = this.remoteDir.getChildren();
      if (this.conf.processSubDirectories) {
         theFiles = (FileObject[])ArrayUtils.addAll(theFiles, this.remoteDir.findFiles(fileFilter));
      }

      long currentTime = System.currentTimeMillis();
      FileObject[] var7 = theFiles;
      int var8 = theFiles.length;

      for(int var9 = 0; var9 < var8; ++var9) {
         FileObject file = var7[var9];
         String path = this.relativizeToRoot(file.getName().getPath());
         LOG.debug("Checking {}", path);
         if (file.getType() != FileType.FILE) {
            LOG.trace("Skipping {} because it is not a file", path);
         } else if (!fileFilter.getRegex().matcher(file.getName().getBaseName()).matches()) {
            LOG.trace("Skipping {} because it does not match the regex", path);
         } else {
            long mTime = this.getModTime(file);
            if (!this.hasProcessingDelayPassed(currentTime, mTime, this.conf.processingDelay)) {
               LOG.trace("File Delay has not been reached for: {}. Ignoring.", path);
            } else {
               RemoteFile tempFile = new FTPRemoteFile(path, mTime, file, this.remoteConfig.configuredPrefix);
               if (fqc.shouldQueue(tempFile)) {
                  LOG.debug("Queuing file {} with modtime {}", tempFile.getFilePath(), tempFile.getLastModified());
                  fileQueue.add(tempFile);
               }
            }
         }
      }

   }

   public void delete(String remotePath) throws IOException {
      FileObject fileObject = this.resolveChild(remotePath);
      fileObject.delete();
   }

   public String archive(String fromPath) throws IOException {
      if (this.archiveURI == null) {
         throw new IOException("No archive directory defined - cannot archive");
      } else {
         String toPath = this.archiveURI.toString() + (fromPath.startsWith("/") ? fromPath.substring(1) : fromPath);
         FileObject toFile = VFS.getManager().resolveFile(toPath, this.archiveOptions);
         toFile.refresh();
         toFile.getParent().createFolder();
         this.resolveChild(fromPath).moveTo(toFile);
         toFile.close();
         return toPath;
      }
   }

   private void setupModTime() {
      this.supportsMDTM = false;
      FtpClient ftpClient = null;
      FtpFileSystem ftpFileSystem = (FtpFileSystem)this.remoteDir.getFileSystem();

      try {
         ftpClient = ftpFileSystem.getClient();
         this.getFtpClient = FTPClientWrapper.class.getDeclaredMethod("getFtpClient");
         this.getFtpClient.setAccessible(true);
         FTPClient rawFtpClient = (FTPClient)this.getFtpClient.invoke(ftpClient);
         rawFtpClient.features();
         this.supportsMDTM = rawFtpClient.getReplyString().contains(FTPCmd.MDTM.getCommand());
      } catch (Exception var7) {
         LOG.trace("Ignoring Exception when determining MDTM support", var7);
      } finally {
         if (ftpClient != null) {
            ftpFileSystem.putClient(ftpClient);
         }

      }

      LOG.info("Using MDTM for more accurate timestamps: {}", this.supportsMDTM);
   }

   private long getModTime(FileObject fileObject) throws FileSystemException {
      long modTime = fileObject.getContent().getLastModifiedTime();
      if (this.supportsMDTM) {
         FtpClient ftpClient = null;
         FtpFileSystem ftpFileSystem = (FtpFileSystem)this.remoteDir.getFileSystem();

         try {
            ftpClient = ftpFileSystem.getClient();
            FTPClient rawFtpClient = (FTPClient)this.getFtpClient.invoke(ftpClient);
            String path = fileObject.getName().getPath();
            if (this.conf.remoteConfig.userDirIsRoot && path.startsWith("/")) {
               path = path.substring(1);
            }

            FTPFile ftpFile = rawFtpClient.mdtmFile(path);
            if (ftpFile != null) {
               modTime = ftpFile.getTimestamp().getTimeInMillis();
            }
         } catch (Exception var12) {
            LOG.trace("Ignoring Exception from MDTM command and falling back to basic timestamp", var12);
         } finally {
            if (ftpClient != null) {
               ftpFileSystem.putClient(ftpClient);
            }

         }
      }

      return modTime;
   }
}
