package com.streamsets.pipeline.lib.remote;

import com.streamsets.pipeline.api.ConfigIssueContext;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.connection.remote.CustomSocketFactory;
import com.streamsets.pipeline.stage.connection.remote.PrivateKeyProvider;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import net.schmizz.sshj.DefaultConfig;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.ConnectionException;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.transport.TransportException;
import net.schmizz.sshj.transport.compression.DelayedZlibCompression;
import net.schmizz.sshj.transport.compression.NoneCompression;
import net.schmizz.sshj.transport.compression.ZlibCompression;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import net.schmizz.sshj.userauth.keyprovider.KeyProvider;
import net.schmizz.sshj.userauth.password.PasswordFinder;
import net.schmizz.sshj.userauth.password.PasswordUtils;
import org.apache.commons.lang.exception.ExceptionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class SFTPRemoteConnector extends RemoteConnector {
   private static final Logger LOG = LoggerFactory.getLogger(SFTPRemoteConnector.class);
   private static final String SFTP_SCHEME = "sftp";
   public static final int DEFAULT_PORT = 22;
   private static final Pattern URL_PATTERN_SFTP = Pattern.compile("(sftp://).*:?.*");
   protected File knownHostsFile;
   protected SSHClient sshClient;
   protected ChrootSFTPClient chrootSFTPClient;
   protected SSHClientRebuilder sshClientRebuilder;
   protected CustomSocketFactory socketFactory;
   protected SFTPConnectionWatchdog connectionWatchdog;

   protected SFTPRemoteConnector(RemoteConfigBean remoteConfig) {
      super(remoteConfig);
   }

   public void initAndConnect(List issues, ConfigIssueContext context, URI remoteURI, Label remoteGroup, Label credGroup) {
      if (this.remoteConfig.connection.credentials.knownHosts != null && !this.remoteConfig.connection.credentials.knownHosts.isEmpty()) {
         this.knownHostsFile = new File(this.remoteConfig.connection.credentials.knownHosts);
      } else {
         this.knownHostsFile = null;
      }

      this.sshClientRebuilder = new SSHClientRebuilder();
      DefaultConfig sshConfig = new DefaultConfig();
      sshConfig.setCompressionFactories(Arrays.asList(new DelayedZlibCompression.Factory(), new ZlibCompression.Factory(), new NoneCompression.Factory()));
      this.socketFactory = new CustomSocketFactory();
      if (this.remoteConfig.connection.enableProxy) {
         try {
            this.socketFactory.setProxy(this.remoteConfig.connection.proxyType, this.remoteConfig.connection.proxyAddress);
         } catch (MalformedURLException var16) {
            LOG.warn(Utils.format("Malformed proxy URL: {}", new Object[]{var16}));
         }
      }

      this.sshClient = new SSHClient(sshConfig);
      this.sshClient.setSocketFactory(this.socketFactory);
      this.sshClientRebuilder.setConfig(sshConfig);
      this.sshClientRebuilder.setSocketFactory(this.socketFactory);
      if (this.remoteConfig.connection.credentials.strictHostChecking) {
         if (this.knownHostsFile != null) {
            if (this.knownHostsFile.exists() && this.knownHostsFile.isFile() && this.knownHostsFile.canRead()) {
               try {
                  this.sshClient.loadKnownHosts(this.knownHostsFile);
                  this.sshClientRebuilder.setKnownHosts(this.knownHostsFile);
               } catch (IOException var15) {
                  issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.knownHosts", Errors.REMOTE_03, new Object[]{this.knownHostsFile}));
               }
            } else {
               issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.knownHosts", Errors.REMOTE_03, new Object[]{this.knownHostsFile}));
            }
         } else {
            issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.strictHostChecking", Errors.REMOTE_04, new Object[0]));
         }
      } else {
         this.sshClient.addHostKeyVerifier(new PromiscuousVerifier());
      }

      String username = this.resolveUsername(remoteURI, issues, context, credGroup);
      this.sshClientRebuilder.setUsername(username);
      KeyProvider keyProvider = null;
      String password = null;

      try {
         switch (this.remoteConfig.connection.credentials.auth) {
            case PRIVATE_KEY:
               String privateKeyPassphrase = this.resolveCredential(this.remoteConfig.connection.credentials.privateKeyPassphrase, "conf.remoteConfig.privateKeyPassphrase", issues, context, credGroup);
               switch (this.remoteConfig.connection.credentials.privateKeyProvider) {
                  case FILE:
                     File privateKeyFile = new File(this.remoteConfig.connection.credentials.privateKey);
                     this.sshClientRebuilder.setKeyLocation(privateKeyFile.getAbsolutePath());
                     if (privateKeyFile.exists() && privateKeyFile.isFile() && privateKeyFile.canRead()) {
                        if (privateKeyPassphrase != null && !privateKeyPassphrase.isEmpty()) {
                           keyProvider = this.sshClient.loadKeys(privateKeyFile.getAbsolutePath(), privateKeyPassphrase);
                           this.sshClientRebuilder.setKeyPassphrase(privateKeyPassphrase);
                           break;
                        }

                        keyProvider = this.sshClient.loadKeys(privateKeyFile.getAbsolutePath());
                        break;
                     }

                     issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.privateKey", Errors.REMOTE_05, new Object[]{this.remoteConfig.connection.credentials.privateKey}));
                     break;
                  case PLAIN_TEXT:
                     String privateKeyPlainText = this.resolveCredential(this.remoteConfig.connection.credentials.privateKeyPlainText, "conf.remoteConfig.privateKeyPlainText", issues, context, credGroup);
                     this.sshClientRebuilder.setKeyPlainText(privateKeyPlainText);
                     if (privateKeyPassphrase != null && !privateKeyPassphrase.isEmpty()) {
                        keyProvider = this.sshClient.loadKeys(privateKeyPlainText, null, PasswordUtils.createOneOff(privateKeyPassphrase.toCharArray()));
                        this.sshClientRebuilder.setKeyPassphrase(privateKeyPassphrase);
                     } else {
                        keyProvider = this.sshClient.loadKeys(privateKeyPlainText, null, null);
                     }
               }

               if (keyProvider != null) {
                  keyProvider.getPrivate();
               }
               break;
            case PASSWORD:
               password = this.resolvePassword(remoteURI, issues, context, credGroup);
               this.sshClientRebuilder.setPassword(password);
         }
      } catch (IOException var17) {
         LOG.error(Errors.REMOTE_10.getMessage(), var17.getMessage(), var17);
         issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig." + (this.remoteConfig.connection.credentials.privateKeyProvider.equals(PrivateKeyProvider.PLAIN_TEXT) ? "privateKeyPlainText" : "privateKey"), Errors.REMOTE_10, new Object[]{var17.getMessage(), var17}));
      }

      if (this.remoteConfig.connection.protocol == Protocol.SFTP && !URL_PATTERN_SFTP.matcher(this.remoteConfig.connection.remoteAddress).matches()) {
         issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_17, new Object[]{this.remoteConfig.connection.remoteAddress, this.remoteConfig.connection.protocol}));
      }

      if (issues.isEmpty()) {
         LOG.info("Connecting and verifying connection to {}", remoteURI);

         try {
            if (this.remoteConfig.maxConnectionInactivity > 0) {
               this.initSFTPConnectionWatchdog();
            }

            this.verifyAndConnect(remoteURI, username, password, keyProvider);
         } catch (IOException var13) {
            LOG.error(Errors.REMOTE_11.getMessage(), new Object[]{remoteURI, var13.getMessage(), var13});
            issues.add(context.createConfigIssue(remoteGroup.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_11, new Object[]{remoteURI.toString(), var13.getMessage(), var13}));
         } catch (InternalError var14) {
            Throwable causeException = ExceptionUtils.getRootCause(var14);
            LOG.error(Errors.REMOTE_20.getMessage(), new Object[]{this.remoteConfig.connection.proxyAddress, causeException.getMessage(), causeException});
            issues.add(context.createConfigIssue(remoteGroup.getLabel(), "conf.remoteConfig.connection.proxyAddress", Errors.REMOTE_20, new Object[]{this.remoteConfig.connection.proxyAddress, causeException.getMessage(), causeException}));
         }
      }

   }

   public void verifyAndConnect(URI remoteURI, String username, String password, KeyProvider keyProvider) throws IOException {
      boolean rebuild = false;
      int tries = this.getInitConnectionTries();
      int i = 0;

      while(i < tries) {
         try {
            this.doVerifyAndConnect(rebuild, remoteURI, username, password, keyProvider);
            break;
         } catch (IOException var11) {
            rebuild = true;
            LOG.warn(String.format("Failed to do verify & connect (%d out of %d) trying to browse remote directory", i + 1, tries), var11);
            if (i + 1 == tries) {
               throw var11;
            }

            try {
               int wait = (i + 1) * 1000;
               LOG.info(String.format("Waiting %d milliseconds for next verify & connect attempt...", wait));
               Thread.sleep((long)wait);
            } catch (InterruptedException var10) {
               LOG.error(Utils.format("Error while waiting for next verify & connect attempt: {}", new Object[]{var10}));
            }

            ++i;
         }
      }

   }

   public void doVerifyAndConnect(boolean rebuild, URI remoteURI, String username, String password, KeyProvider keyProvider) throws IOException {
      if (rebuild) {
         this.sshClient = this.sshClientRebuilder.build();
      } else {
         this.sshClientRebuilder.setHostPort(remoteURI.getHost(), remoteURI.getPort());
         this.sshClientRebuilder.setSocketTimeout(this.sshClient.getTimeout());
         this.sshClientRebuilder.setConnectionTimeout(this.sshClient.getConnectTimeout());
         this.sshClient.connect(remoteURI.getHost(), remoteURI.getPort());
         switch (this.remoteConfig.connection.credentials.auth) {
            case PRIVATE_KEY:
               this.sshClient.authPublickey(username, new KeyProvider[]{keyProvider});
               break;
            case PASSWORD:
               this.sshClient.authPassword(username, password);
         }

         this.sshClient.setTimeout(this.remoteConfig.socketTimeout * 1000);
         this.sshClient.setConnectTimeout(this.remoteConfig.connectionTimeout * 1000);
      }

      String remotePath = remoteURI.getPath().trim();
      if (remotePath.isEmpty()) {
         remotePath = "/";
      }

      SFTPClient sftpClientRaw = this.sshClient.newSFTPClient();
      sftpClientRaw.getSFTPEngine().setTimeoutMs(this.remoteConfig.dataTimeout * 1000);
      SFTPClientWrapper sftpClientWrapper = new SFTPClientWrapper(sftpClientRaw, this.connectionWatchdog);
      this.chrootSFTPClient = new ChrootSFTPClient(sftpClientWrapper, remotePath, this.remoteConfig.userDirIsRoot, this.remoteConfig.createPathIfNotExists, this.remoteConfig.disableReadAheadStream);
      if (this.connectionWatchdog != null) {
         this.connectionWatchdog.start();
      }

      this.chrootSFTPClient.ls();
   }

   public void verifyAndReconnect() throws StageException {
      this.verifyAndReconnect(false);
   }

   public void verifyAndForceReconnect() {
      this.verifyAndReconnect(true);
   }

   public void verifyAndReconnect(boolean reconnect) {
      boolean interrupted = false;
      int i = 0;

      while(i < selfRecoveryTries && !interrupted) {
         try {
            LOG.debug(String.format("Doing verify & reconnect attempt %d out of %d trying to browse remote directory", i + 1, selfRecoveryTries));
            this.doVerifyAndReconnect(reconnect);
            break;
         } catch (IOException var7) {
            reconnect = true;
            LOG.warn(String.format("Failed to do verify & reconnect (%d out of %d) trying to browse remote directory", i + 1, selfRecoveryTries), var7);
            if (i + 1 == selfRecoveryTries) {
               throw new StageException(Errors.REMOTE_09, new Object[]{var7.getMessage(), var7});
            }

            try {
               int wait = (i + 1) * 5000;
               LOG.info(String.format("Waiting %d milliseconds for next verify & reconnect attempt...", wait));
               Thread.sleep((long)wait);
            } catch (InterruptedException var6) {
               interrupted = true;
               LOG.error(Utils.format("Error while waiting for next verify & connect attempt: {}", new Object[]{var6}));
            }

            ++i;
         }
      }

   }

   public void doVerifyAndReconnect(boolean reconnect) throws IOException {
      LOG.debug("Verifying connection to remote server...");
      if (reconnect) {
         if (this.connectionWatchdog != null) {
            LOG.debug("Stopping connection watchdog...");
            LOG.debug("Closing previous clients...");
            this.connectionWatchdog.resetThread();
         }

         LOG.debug("Trying to reconnect to remote server...");
         this.sshClient = this.sshClientRebuilder.build();
         SFTPClient sftpClient = this.sshClient.newSFTPClient();
         sftpClient.getSFTPEngine().setTimeoutMs(this.remoteConfig.dataTimeout * 1000);
         SFTPClientWrapper sftpClientWrapper = new SFTPClientWrapper(sftpClient, this.connectionWatchdog);
         this.chrootSFTPClient.setSFTPClientWrapper(sftpClientWrapper);
         LOG.debug("Reconnected to remote server!");
         LOG.debug("Restarting connection watchdog...");
      }

      LOG.debug("Doing ls on connection to remote server...");
      if (this.connectionWatchdog != null && !this.connectionWatchdog.isStarted()) {
         this.connectionWatchdog.start();
      }

      this.chrootSFTPClient.ls();
      LOG.debug("Successful ls on connection to remote server!");
      LOG.debug("Connection to remote server verified and updated!");
   }

   public void close() throws IOException {
      try {
         this.closeConnections();
      } finally {
         if (this.connectionWatchdog != null) {
            this.connectionWatchdog.interrupt();
         }

      }

   }

   public void closeConnections() {
      if (this.chrootSFTPClient != null) {
         try {
            this.chrootSFTPClient.close();
         } catch (ConnectionException var4) {
            LOG.debug(Utils.format("SFTP Connection was already closed: {}", new Object[]{var4}));
         } catch (IOException var5) {
            LOG.debug(Utils.format("Could not close SFTP connection due to error: {}", new Object[]{var5}));
         }
      }

      if (this.sshClient != null) {
         try {
            this.sshClient.close();
         } catch (TransportException var2) {
            LOG.debug(Utils.format("SSH connection was already closed: {}", new Object[]{var2}));
         } catch (IOException var3) {
            LOG.debug(Utils.format("Could not close SSH connection due to error: {}", new Object[]{var3}));
         }
      }

   }

   public void initSFTPConnectionWatchdog() {
      try {
         this.connectionWatchdog = new SFTPConnectionWatchdog(this::verifyAndForceReconnect, this::closeConnections, (long)this.remoteConfig.maxConnectionInactivity);
      } catch (IOException var2) {
         LOG.error(Utils.format("Error while creating the connection watcher: {}", new Object[]{var2}));
      }

   }

   protected static String slashify(String file) {
      return StringUtils.prependIfMissing(file, "/", new CharSequence[0]);
   }
}
