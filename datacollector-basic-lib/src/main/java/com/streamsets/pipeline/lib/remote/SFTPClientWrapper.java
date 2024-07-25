package com.streamsets.pipeline.lib.remote;

import java.io.Closeable;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.schmizz.sshj.sftp.FileAttributes;
import net.schmizz.sshj.sftp.FileMode;
import net.schmizz.sshj.sftp.OpenMode;
import net.schmizz.sshj.sftp.RemoteResourceFilter;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.sftp.SFTPEngine;
import net.schmizz.sshj.sftp.SFTPException;
import net.schmizz.sshj.sftp.SFTPFileTransfer;
import net.schmizz.sshj.xfer.LocalDestFile;
import net.schmizz.sshj.xfer.LocalSourceFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SFTPClientWrapper implements Closeable {
   private final SFTPClient sftpClient;
   private final SFTPConnectionWatchdog connectionWatchdog;
   private static final Logger LOG = LoggerFactory.getLogger(SFTPClientWrapper.class);

   public SFTPClientWrapper(SFTPClient sftpClient, SFTPConnectionWatchdog connectionWatchdog) {
      this.sftpClient = sftpClient;
      this.connectionWatchdog = connectionWatchdog;
   }

   public SFTPClientWrapper(SFTPClient sftpClient) {
      this(sftpClient, null);
   }

   public void keepAlive() {
      if (this.connectionWatchdog != null) {
         this.connectionWatchdog.tick();
      }

   }

   public SFTPEngine getSFTPEngine() {
      return this.sftpClient.getSFTPEngine();
   }

   public SFTPFileTransfer getFileTransfer() {
      return this.sftpClient.getFileTransfer();
   }

   public List ls(String path) throws IOException {
      this.keepAlive();
      List result = this.sftpClient.ls(path, null);
      this.keepAlive();
      return result;
   }

   public List ls(String path, RemoteResourceFilter filter) throws IOException {
      this.keepAlive();
      List result = this.sftpClient.ls(path, filter);
      this.keepAlive();
      return result;
   }

   public net.schmizz.sshj.sftp.RemoteFile open(String filename, Set mode, FileAttributes attrs) throws IOException {
      this.keepAlive();
      net.schmizz.sshj.sftp.RemoteFile remoteFile = this.sftpClient.open(filename, mode, attrs);
      this.keepAlive();
      return remoteFile;
   }

   public net.schmizz.sshj.sftp.RemoteFile open(String filename, Set mode) throws IOException {
      this.keepAlive();
      net.schmizz.sshj.sftp.RemoteFile remoteFile = this.sftpClient.open(filename, mode, FileAttributes.EMPTY);
      this.keepAlive();
      return remoteFile;
   }

   public net.schmizz.sshj.sftp.RemoteFile open(String filename) throws IOException {
      this.keepAlive();
      net.schmizz.sshj.sftp.RemoteFile remoteFile = this.sftpClient.open(filename, EnumSet.of(OpenMode.READ));
      this.keepAlive();
      return remoteFile;
   }

   public void mkdir(String dirname) throws IOException {
      this.keepAlive();
      this.sftpClient.mkdir(dirname);
      this.keepAlive();
   }

   public void mkdirs(String path) throws IOException {
      this.keepAlive();
      this.sftpClient.mkdirs(path);
      this.keepAlive();
   }

   public FileAttributes statExistence(String path) throws IOException {
      this.keepAlive();
      FileAttributes fileAttributes = null;

      try {
         fileAttributes = this.sftpClient.statExistence(path);
      } catch (SFTPException var4) {
         LOG.error(com.streamsets.pipeline.stage.destination.remote.Errors.REMOTE_UPLOAD_05.getMessage(), path);
      }

      this.keepAlive();
      return fileAttributes;
   }

   public void rename(String oldpath, String newpath) throws IOException {
      this.keepAlive();
      this.sftpClient.rename(oldpath, newpath);
      this.keepAlive();
   }

   public void rename(String oldpath, String newpath, Set renameFlags) throws IOException {
      this.keepAlive();
      this.sftpClient.rename(oldpath, newpath, renameFlags);
      this.keepAlive();
   }

   public void rm(String filename) throws IOException {
      this.keepAlive();
      this.sftpClient.rm(filename);
      this.keepAlive();
   }

   public void rmdir(String dirname) throws IOException {
      this.keepAlive();
      this.sftpClient.rmdir(dirname);
      this.keepAlive();
   }

   public void symlink(String linkpath, String targetpath) throws IOException {
      this.keepAlive();
      this.sftpClient.symlink(linkpath, targetpath);
      this.keepAlive();
   }

   public int version() {
      return this.sftpClient.version();
   }

   public void setattr(String path, FileAttributes attrs) throws IOException {
      this.keepAlive();
      this.sftpClient.setattr(path, attrs);
      this.keepAlive();
   }

   public int uid(String path) throws IOException {
      this.keepAlive();
      int uid = this.sftpClient.uid(path);
      this.keepAlive();
      return uid;
   }

   public int gid(String path) throws IOException {
      this.keepAlive();
      int gid = this.sftpClient.gid(path);
      this.keepAlive();
      return gid;
   }

   public long atime(String path) throws IOException {
      this.keepAlive();
      long atime = this.sftpClient.atime(path);
      this.keepAlive();
      return atime;
   }

   public long mtime(String path) throws IOException {
      this.keepAlive();
      long mtime = this.sftpClient.mtime(path);
      this.keepAlive();
      return mtime;
   }

   public Set perms(String path) throws IOException {
      this.keepAlive();
      Set perms = this.sftpClient.perms(path);
      this.keepAlive();
      return perms;
   }

   public FileMode mode(String path) throws IOException {
      this.keepAlive();
      FileMode fileMode = this.sftpClient.mode(path);
      this.keepAlive();
      return fileMode;
   }

   public FileMode.Type type(String path) throws IOException {
      this.keepAlive();
      FileMode.Type type = this.sftpClient.type(path);
      this.keepAlive();
      return type;
   }

   public String readlink(String path) throws IOException {
      this.keepAlive();
      String link = this.sftpClient.readlink(path);
      this.keepAlive();
      return link;
   }

   public FileAttributes stat(String path) throws IOException {
      this.keepAlive();
      FileAttributes fileAttributes = this.sftpClient.stat(path);
      this.keepAlive();
      return fileAttributes;
   }

   public FileAttributes lstat(String path) throws IOException {
      this.keepAlive();
      FileAttributes fileAttributes = this.sftpClient.lstat(path);
      this.keepAlive();
      return fileAttributes;
   }

   public void chown(String path, int uid) throws IOException {
      this.keepAlive();
      this.sftpClient.chown(path, uid);
      this.keepAlive();
   }

   public void chmod(String path, int perms) throws IOException {
      this.keepAlive();
      this.sftpClient.chmod(path, perms);
      this.keepAlive();
   }

   public void chgrp(String path, int gid) throws IOException {
      this.keepAlive();
      this.sftpClient.chgrp(path, gid);
      this.keepAlive();
   }

   public void truncate(String path, long size) throws IOException {
      this.keepAlive();
      this.sftpClient.truncate(path, size);
      this.keepAlive();
   }

   public String canonicalize(String path) throws IOException {
      this.keepAlive();
      String canonical = this.sftpClient.canonicalize(path);
      this.keepAlive();
      return canonical;
   }

   public long size(String path) throws IOException {
      this.keepAlive();
      long size = this.sftpClient.size(path);
      this.keepAlive();
      return size;
   }

   public void get(String source, String dest) throws IOException {
      this.keepAlive();
      this.sftpClient.get(source, dest);
      this.keepAlive();
   }

   public void put(String source, String dest) throws IOException {
      this.keepAlive();
      this.sftpClient.put(source, dest);
      this.keepAlive();
   }

   public void get(String source, LocalDestFile dest) throws IOException {
      this.keepAlive();
      this.sftpClient.get(source, dest);
      this.keepAlive();
   }

   public void put(LocalSourceFile source, String dest) throws IOException {
      this.keepAlive();
      this.sftpClient.put(source, dest);
      this.keepAlive();
   }

   public void close() throws IOException {
      this.sftpClient.close();
      if (this.connectionWatchdog != null) {
         this.connectionWatchdog.interrupt();
      }

   }
}
