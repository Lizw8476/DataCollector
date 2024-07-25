package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.lib.remote.ChrootSFTPClient;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import com.streamsets.pipeline.lib.remote.SFTPRemoteConnector;
import com.streamsets.pipeline.lib.remote.SFTPRemoteFile;
import java.io.IOException;
import java.net.FileNameMap;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import net.schmizz.sshj.sftp.FileAttributes;
import net.schmizz.sshj.sftp.RemoteResourceFilter;
import net.schmizz.sshj.sftp.FileMode.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class SFTPRemoteDownloadSourceDelegate extends SFTPRemoteConnector implements RemoteDownloadSourceDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(SFTPRemoteDownloadSourceDelegate.class);
   private final RemoteDownloadConfigBean conf;

   SFTPRemoteDownloadSourceDelegate(RemoteDownloadConfigBean conf) {
      super(conf.remoteConfig);
      this.conf = conf;
   }

   public void initAndConnect(List issues, Source.Context context, URI remoteURI, String archiveDir) {
      super.initAndConnect(issues, context, remoteURI, Groups.REMOTE, Groups.CREDENTIALS);
      if (issues.isEmpty() && archiveDir != null) {
         try {
            this.chrootSFTPClient.setArchiveDir(archiveDir, this.conf.archiveDirUserDirIsRoot);
         } catch (IOException var6) {
            issues.add(context.createConfigIssue(Groups.POST_PROCESSING.name(), "conf.remoteConfig.archiveDir", Errors.REMOTE_DOWNLOAD_08, new Object[]{var6.getMessage(), var6}));
         }
      }

      if (issues.isEmpty() && !this.remoteConfig.disableReadAheadStream) {
         int wholeFileMaxObjectLen = this.conf.dataFormatConfig.wholeFileMaxObjectLen;
         if (wholeFileMaxObjectLen > 0) {
            this.chrootSFTPClient.setBufferSizeReadAheadStream(wholeFileMaxObjectLen);
         } else {
            this.chrootSFTPClient.setBufferSizeReadAheadStream(-1);
         }
      }

   }

   public Offset createOffset(String file) throws IOException {
      FileAttributes attributes = this.chrootSFTPClient.stat(file);
      return new Offset(slashify(file), convertSecsToMillis(attributes.getMtime()), "0");
   }

   public long populateMetadata(String remotePath, Map metadata) throws IOException {
      FileAttributes remoteAttributes = this.chrootSFTPClient.stat(remotePath);
      long size = remoteAttributes.getSize();
      metadata.put("size", size);
      metadata.put("mtime", convertSecsToMillis(remoteAttributes.getMtime()));
      metadata.put("contentType", this.determineContentType(remotePath));
      metadata.put("contentEncoding", null);
      return size;
   }

   private String determineContentType(String remotePath) {
      String name = Paths.get(remotePath).getFileName().toString();
      FileNameMap fileNameMap = URLConnection.getFileNameMap();
      return fileNameMap.getContentTypeFor(name);
   }

   public void queueFiles(FileQueueChecker fqc, NavigableSet fileQueue, FileFilter fileFilter) throws IOException {
      this.verifyAndReconnect();
      this.queueFiles(fqc, fileQueue, fileFilter, null);
   }

   private void queueFiles(FileQueueChecker queueChecker, NavigableSet fileQueue, FileFilter fileFilter, String remoteDirPath) throws IOException {
      List theFiles = remoteDirPath == null ? this.chrootSFTPClient.ls((RemoteResourceFilter)fileFilter) : this.chrootSFTPClient.ls(remoteDirPath, fileFilter);
      long currentTime = System.currentTimeMillis();
      Iterator var8 = theFiles.iterator();

      while(true) {
         while(var8.hasNext()) {
            ChrootSFTPClient.SimplifiedRemoteResourceInfo remoteFileInfo = (ChrootSFTPClient.SimplifiedRemoteResourceInfo)var8.next();
            LOG.debug("Checking {}", remoteFileInfo.getPath());
            if (this.conf.processSubDirectories && remoteFileInfo.getType() == Type.DIRECTORY) {
               LOG.trace("Recursively looking for subdirectories under: {}", remoteFileInfo.getPath());
               this.queueFiles(queueChecker, fileQueue, fileFilter, remoteFileInfo.getPath());
            } else if (remoteFileInfo.getType() != Type.REGULAR) {
               LOG.trace("Skipping {} because it is not a file", remoteFileInfo.getPath());
            } else {
               long mTime = convertSecsToMillis(remoteFileInfo.getModifiedTime());
               if (!this.hasProcessingDelayPassed(currentTime, mTime, this.conf.processingDelay)) {
                  LOG.trace("File Delay has not been reached for: {}. Ignoring.", remoteFileInfo.getPath());
               } else {
                  LOG.trace("Found candidate file to be queued: {}", remoteFileInfo.getPath());
                  RemoteFile tempFile = new SFTPRemoteFile(slashify(remoteFileInfo.getPath()), mTime, this.chrootSFTPClient, this.remoteConfig.configuredPrefix);
                  if (queueChecker.shouldQueue(tempFile)) {
                     LOG.debug("Queuing file {} with modtime {}", tempFile.getFilePath(), tempFile.getLastModified());
                     fileQueue.add(tempFile);
                  }
               }
            }
         }

         return;
      }
   }

   public boolean hasProcessingDelayPassed(long currentTime, long lastModified, long processingDelay) {
      long lastModifiedAtZone = this.convertToSystemTimezone(lastModified);
      return RemoteDownloadSourceDelegate.super.hasProcessingDelayPassed(currentTime, lastModifiedAtZone, processingDelay);
   }

   private long convertToSystemTimezone(long lastModified) {
      LocalDateTime utcLastModified = LocalDateTime.ofInstant(Instant.ofEpochMilli(lastModified), ZoneId.of("UTC"));
      return utcLastModified.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
   }

   public void delete(String remotePath) throws IOException {
      this.chrootSFTPClient.delete(remotePath);
   }

   public String archive(String fromPath) throws IOException {
      return this.chrootSFTPClient.archive(fromPath);
   }

   private static long convertSecsToMillis(long secs) {
      return secs * 1000L;
   }
}
