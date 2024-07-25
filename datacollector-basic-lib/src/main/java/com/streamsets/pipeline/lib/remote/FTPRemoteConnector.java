package com.streamsets.pipeline.lib.remote;

import com.streamsets.datacollector.security.KeyStoreBuilder;
import com.streamsets.pipeline.api.ConfigIssueContext;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.tls.CredentialValueBean;
import com.streamsets.pipeline.lib.tls.KeyStoreType;
import com.streamsets.pipeline.stage.connection.remote.CustomSocketFactory;
import com.streamsets.pipeline.stage.connection.remote.FTPSTrustStore;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.ws.rs.core.UriBuilder;
import org.apache.commons.net.util.KeyManagerUtils;
import org.apache.commons.net.util.TrustManagerUtils;
import org.apache.commons.vfs2.FileObject;
import org.apache.commons.vfs2.FileSystem;
import org.apache.commons.vfs2.FileSystemException;
import org.apache.commons.vfs2.FileSystemOptions;
import org.apache.commons.vfs2.NameScope;
import org.apache.commons.vfs2.VFS;
import org.apache.commons.vfs2.auth.StaticUserAuthenticator;
import org.apache.commons.vfs2.impl.DefaultFileSystemConfigBuilder;
import org.apache.commons.vfs2.provider.ftp.FtpFileSystemConfigBuilder;
import org.apache.commons.vfs2.provider.ftps.FtpsFileSystemConfigBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class FTPRemoteConnector extends RemoteConnector {
   private static final Logger LOG = LoggerFactory.getLogger(FTPRemoteConnector.class);
   private static final String FTP_SCHEME = "ftp";
   private static final String FTPS_SCHEME = "ftps";
   public static final int DEFAULT_PORT = 21;
   private static final Pattern URL_PATTERN_FTP = Pattern.compile("(ftp://).*:?.*");
   private static final Pattern URL_PATTERN_FTPS = Pattern.compile("(ftps://).*:?.*");
   protected FileSystemOptions options;
   protected URI remoteURI;
   protected FileObject remoteDir;
   protected CustomSocketFactory socketFactory;

   protected FTPRemoteConnector(RemoteConfigBean remoteConfig) {
      super(remoteConfig);
   }

   protected void initAndConnect(List issues, ConfigIssueContext context, URI remoteURI, Label remoteGroup, Label credGroup) {
      LOG.info("Starting connection to remote server");
      this.options = new FileSystemOptions();
      this.remoteURI = remoteURI;
      String trustStorePassword;
      switch (this.remoteConfig.connection.credentials.auth) {
         case PRIVATE_KEY:
            issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.privateKey", Errors.REMOTE_06, new Object[0]));
            break;
         case PASSWORD:
            String username = this.resolveUsername(remoteURI, issues, context, credGroup);
            trustStorePassword = this.resolvePassword(remoteURI, issues, context, credGroup);
            if (remoteURI.getUserInfo() != null) {
               remoteURI = UriBuilder.fromUri(remoteURI).userInfo(null).build(new Object[0]);
            }

            StaticUserAuthenticator authenticator = new StaticUserAuthenticator(remoteURI.getHost(), username, trustStorePassword);

            try {
               DefaultFileSystemConfigBuilder.getInstance().setUserAuthenticator(this.options, authenticator);
            } catch (FileSystemException var13) {
               LOG.error("Unexpected Exception", var13);
            }
      }

      FtpFileSystemConfigBuilder configBuilder = FtpFileSystemConfigBuilder.getInstance();
      this.socketFactory = new CustomSocketFactory();
      if (this.remoteConfig.connection.enableProxy) {
         try {
            this.socketFactory.setProxy(this.remoteConfig.connection.proxyType, this.remoteConfig.connection.proxyAddress);
            ((FtpFileSystemConfigBuilder)configBuilder).setProxy(this.options, this.socketFactory.getProxy());
         } catch (MalformedURLException var12) {
            issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.connection.proxyAddress", Errors.REMOTE_19, new Object[]{this.remoteConfig.connection.proxyAddress}));
         }
      }

      if (remoteURI.getScheme() != null) {
         if (remoteURI.getScheme().equals("ftps")) {
            configBuilder = FtpsFileSystemConfigBuilder.getInstance();
            FtpsFileSystemConfigBuilder.getInstance().setFtpsMode(this.options, this.remoteConfig.connection.ftpsMode.getMode());
            FtpsFileSystemConfigBuilder.getInstance().setDataChannelProtectionLevel(this.options, this.remoteConfig.connection.ftpsDataChannelProtectionLevel.getLevel());
            KeyStore trustStore;
            if (this.remoteConfig.connection.credentials.useFTPSClientCert) {
               trustStorePassword = this.resolveCredential(this.remoteConfig.ftpsClientCertKeystorePassword, "conf.remoteConfig.ftpsClientCertKeystorePassword", issues, context, credGroup);
               trustStore = null;
               if (this.remoteConfig.useRemoteKeyStore) {
                  if (this.remoteConfig.ftpsCertificateChain.isEmpty()) {
                     issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.ftpsCertificateChain", Errors.REMOTE_16, new Object[0]));
                  } else {
                     trustStore = (new KeyStoreBuilder()).addCertificatePem(((CredentialValueBean)this.remoteConfig.ftpsCertificateChain.get(0)).get()).addPrivateKey(this.remoteConfig.ftpsPrivateKey.get(), "", (List)this.remoteConfig.ftpsCertificateChain.stream().map(CredentialValueBean::get).collect(Collectors.toList())).build();
                  }
               } else {
                  trustStore = this.loadKeyStore(this.remoteConfig.ftpsClientCertKeystoreFile, "conf.remoteConfig.ftpsClientCertKeystoreFile", trustStorePassword, this.remoteConfig.ftpsClientCertKeystoreType, true, issues, context, credGroup);
               }

               if (trustStore != null) {
                  this.setFtpsUserKeyManagerOrTrustManager(trustStore, "conf.remoteConfig.ftpsClientCertKeystoreFile", trustStorePassword, true, issues, context, credGroup);
               }
            }

            trustStorePassword = this.resolveCredential(this.remoteConfig.ftpsTruststorePassword, "conf.remoteConfig.ftpsTruststorePassword", issues, context, credGroup);
            switch (this.remoteConfig.connection.credentials.ftpsTrustStoreProvider) {
               case FILE:
               case REMOTE_TRUSTSTORE:
                  if (this.remoteConfig.connection.credentials.ftpsTrustStoreProvider == FTPSTrustStore.REMOTE_TRUSTSTORE) {
                     KeyStoreBuilder builder = new KeyStoreBuilder();
                     this.remoteConfig.ftpsTrustedCertificates.forEach((cert) -> {
                        builder.addCertificatePem(cert.get());
                     });
                     trustStore = builder.build();
                  } else {
                     trustStore = this.loadKeyStore(this.remoteConfig.ftpsTruststoreFile, "conf.remoteConfig.ftpsTruststoreFile", trustStorePassword, this.remoteConfig.ftpsClientCertKeystoreType, false, issues, context, credGroup);
                  }

                  this.setFtpsUserKeyManagerOrTrustManager(trustStore, "conf.remoteConfig.ftpsTruststoreFile", trustStorePassword, false, issues, context, credGroup);
                  break;
               case JVM_DEFAULT:
                  try {
                     FtpsFileSystemConfigBuilder.getInstance().setTrustManager(this.options, TrustManagerUtils.getDefaultTrustManager(null));
                  } catch (GeneralSecurityException var11) {
                     issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.ftpsTruststoreFile", Errors.REMOTE_14, new Object[]{"trust", "JVM", var11.getMessage(), var11}));
                  }
                  break;
               case ALLOW_ALL:
               default:
                  FtpsFileSystemConfigBuilder.getInstance().setTrustManager(this.options, TrustManagerUtils.getAcceptAllTrustManager());
            }
         }
      } else {
         issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_18, new Object[]{this.remoteConfig.connection.remoteAddress}));
      }

      ((FtpFileSystemConfigBuilder)configBuilder).setPassiveMode(this.options, true);
      ((FtpFileSystemConfigBuilder)configBuilder).setUserDirIsRoot(this.options, this.remoteConfig.userDirIsRoot);
      if (this.remoteConfig.socketTimeout > 0) {
         ((FtpFileSystemConfigBuilder)configBuilder).setSoTimeout(this.options, this.remoteConfig.socketTimeout * 1000);
      }

      if (this.remoteConfig.connectionTimeout > 0) {
         ((FtpFileSystemConfigBuilder)configBuilder).setConnectTimeout(this.options, this.remoteConfig.connectionTimeout * 1000);
      }

      if (this.remoteConfig.dataTimeout > 0) {
         ((FtpFileSystemConfigBuilder)configBuilder).setDataTimeout(this.options, this.remoteConfig.dataTimeout * 1000);
      }

      if (this.remoteConfig.connection.protocol == Protocol.FTP && !URL_PATTERN_FTP.matcher(this.remoteConfig.connection.remoteAddress).matches() || this.remoteConfig.connection.protocol == Protocol.FTPS && !URL_PATTERN_FTPS.matcher(this.remoteConfig.connection.remoteAddress).matches()) {
         issues.add(context.createConfigIssue(credGroup.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_17, new Object[]{this.remoteConfig.connection.remoteAddress, this.remoteConfig.connection.protocol}));
      }

      if (issues.isEmpty()) {
         LOG.info("Connecting to {}", remoteURI);

         try {
            this.remoteDir = VFS.getManager().resolveFile(remoteURI.toString(), this.options);
            this.remoteDir.refresh();
            if (this.remoteConfig.createPathIfNotExists && !this.remoteDir.exists()) {
               this.remoteDir.createFolder();
            }

            this.remoteDir.getChildren();
         } catch (FileSystemException var10) {
            LOG.error(Errors.REMOTE_11.getMessage(), new Object[]{remoteURI.toString(), var10.getMessage(), var10});
            issues.add(context.createConfigIssue(remoteGroup.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_11, new Object[]{remoteURI.toString(), var10.getMessage(), var10}));
         }
      }

   }

   public void verifyAndReconnect() throws StageException {
      boolean reconnect = false;
      int i = 0;

      while(i < selfRecoveryTries - 1) {
         try {
            LOG.debug(String.format("Doing verify & reconnect attempt %d out of %d trying to refresh remote directory", i + 1, selfRecoveryTries));
            this.doVerifyAndReconnect(reconnect);
            return;
         } catch (FileSystemException var7) {
            reconnect = true;
            LOG.warn(String.format("Failed to do verify & reconnect (%d out of %d) trying to refresh remote directory", i + 1, selfRecoveryTries), var7);

            try {
               int wait = (i + 1) * 5000;
               LOG.info(String.format("Waiting %d milliseconds for next verify & reconnect attempt...", wait));
               Thread.sleep((long)wait);
            } catch (InterruptedException var6) {
            }

            ++i;
         }
      }

      try {
         LOG.debug("Doing last verify & reconnect attempt trying to refresh remote directory");
         this.doVerifyAndReconnect(reconnect);
      } catch (FileSystemException var5) {
         LOG.error("Last verify & reconnect attempt trying to refresh remote directory failed", var5);
         throw new StageException(Errors.REMOTE_09, new Object[]{var5.getMessage(), var5});
      }
   }

   private void doVerifyAndReconnect(boolean reconnect) throws FileSystemException {
      LOG.debug("Verifying connection to remote server...");
      if (reconnect) {
         LOG.debug("Trying to reconnect to remote server...");
         this.remoteDir = VFS.getManager().resolveFile(this.remoteURI.toString(), this.options);
         LOG.debug("Reconnected to remote server!");
      }

      LOG.debug("Doing refresh on connection to remote server...");
      this.remoteDir.refresh();
      this.remoteDir.getChildren();
      this.remoteDir.refresh();
      LOG.debug("Successful refresh on connection to remote server!");
      LOG.debug("Connection to remote server verified and updated!");
   }

   public void close() throws IOException {
      if (this.remoteDir != null) {
         this.remoteDir.close();
         FileSystem fs = this.remoteDir.getFileSystem();
         this.remoteDir.getFileSystem().getFileSystemManager().closeFileSystem(fs);
      }

   }

   protected String relativizeToRoot(String path) {
      return "/" + Paths.get(this.remoteDir.getName().getPath()).relativize(Paths.get(path)).toString();
   }

   protected FileObject resolveChild(String path) throws IOException {
      if (path.startsWith("/")) {
         path = path.substring(1);
      }

      return this.remoteDir.resolveFile(path, NameScope.DESCENDENT);
   }

   private void setFtpsUserKeyManagerOrTrustManager(KeyStore keystore, String fileConfigName, String keyStorePassword, boolean isKeyStore, List issues, ConfigIssueContext context, Label group) {
      try {
         if (isKeyStore) {
            FtpsFileSystemConfigBuilder.getInstance().setKeyManager(this.options, KeyManagerUtils.createClientKeyManager(keystore, null, keyStorePassword));
         } else {
            FtpsFileSystemConfigBuilder.getInstance().setTrustManager(this.options, TrustManagerUtils.getDefaultTrustManager(keystore));
         }
      } catch (GeneralSecurityException var9) {
         issues.add(context.createConfigIssue(group.getLabel(), fileConfigName, Errors.REMOTE_15, new Object[]{isKeyStore ? "key" : "trust", var9.getMessage(), var9}));
      }

   }

   private KeyStore loadKeyStore(String file, String fileConfigName, String password, KeyStoreType keyStoreType, boolean isKeystore, List issues, ConfigIssueContext context, Label group) {
      KeyStore keyStore;
      if (file != null && !file.isEmpty()) {
         File keystoreFile = new File(file);

         try {
            keyStore = KeyStore.getInstance(keyStoreType.getJavaValue());
            char[] passwordArr = password != null ? password.toCharArray() : null;
            FileInputStream fin = new FileInputStream(file);

            try {
               keyStore.load(fin, passwordArr);
            } catch (Throwable var16) {
               try {
                  fin.close();
               } catch (Throwable var15) {
                  var16.addSuppressed(var15);
               }

               throw var16;
            }

            fin.close();
         } catch (GeneralSecurityException | IOException var17) {
            keyStore = null;
            issues.add(context.createConfigIssue(group.getLabel(), fileConfigName, Errors.REMOTE_14, new Object[]{isKeystore ? "key" : "trust", keystoreFile.getAbsolutePath(), var17.getMessage(), var17}));
         }
      } else {
         keyStore = null;
         if (isKeystore) {
            issues.add(context.createConfigIssue(group.getLabel(), fileConfigName, Errors.REMOTE_12, new Object[0]));
         } else {
            issues.add(context.createConfigIssue(group.getLabel(), fileConfigName, Errors.REMOTE_13, new Object[0]));
         }
      }

      return keyStore;
   }
}
