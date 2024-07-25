package com.streamsets.pipeline.lib.remote;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConfigIssueContext;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import com.streamsets.pipeline.stage.connection.remote.RemoteConnection;
import com.streamsets.pipeline.stage.connection.remote.RemoteConnectionGroups;
import com.streamsets.pipeline.stage.destination.remote.Groups;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import javax.ws.rs.core.UriBuilder;
import net.schmizz.sshj.DefaultConfig;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.transport.compression.DelayedZlibCompression;
import net.schmizz.sshj.transport.compression.NoneCompression;
import net.schmizz.sshj.transport.compression.ZlibCompression;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import net.schmizz.sshj.userauth.keyprovider.KeyProvider;
import org.apache.commons.vfs2.FileObject;
import org.apache.commons.vfs2.FileSystemException;
import org.apache.commons.vfs2.FileSystemOptions;
import org.apache.commons.vfs2.VFS;
import org.apache.commons.vfs2.auth.StaticUserAuthenticator;
import org.apache.commons.vfs2.impl.DefaultFileSystemConfigBuilder;
import org.apache.commons.vfs2.provider.ftps.FtpsFileSystemConfigBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 2,
   label = "SFTP/FTP/FTPS Connection Verifier",
   description = "Verifies connection to SFTP/FTP/FTPS",
   upgraderDef = "upgrader/RemoteConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(RemoteConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_REMOTE_FILE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class RemoteConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(RemoteConnectionVerifier.class);
   protected FileSystemOptions options;
   protected FileObject remoteDir;
   protected File knownHostsFile;
   protected SSHClient sshClient;
   protected ChrootSFTPClient sftpClient;
   protected SSHClientRebuilder sshClientRebuilder;
   private static final String FTPS_SCHEME = "ftps";
   private static final Groups REMOTE_GROUP;
   private static final Groups CRED_GROUP;
   private static final String CONN_PREFIX = "connection.";
   private static final String CONN_CRED_PREFIX = "connection.credentials.";
   private static final String USER_INFO_SEPARATOR = ":";
   private static final Pattern URL_PATTERN_FTP;
   private static final Pattern URL_PATTERN_FTPS;
   private static final Pattern URL_PATTERN_SFTP;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_REMOTE_FILE",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public RemoteConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      if (this.connection.protocol == Protocol.SFTP) {
         this.SFTPinitAndConnect(issues, this.getContext(), this.connection);
      } else {
         this.FTPinitAndConnect(issues, this.getContext(), this.connection);
      }

      return issues;
   }

   protected void FTPinitAndConnect(List issues, ConfigIssueContext context, RemoteConnection connection) {
      LOG.info("Starting connection to remote server");
      this.options = new FileSystemOptions();
      URI remoteURI = getURI(connection, issues, this.getContext());
      switch (connection.credentials.auth) {
         case PRIVATE_KEY:
            issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.privateKey", Errors.REMOTE_06, new Object[0]));
            break;
         case PASSWORD:
            String username = this.resolveUsername(remoteURI, issues, context);
            String password = this.resolvePassword(remoteURI, issues, context);
            if (remoteURI.getUserInfo() != null) {
               remoteURI = UriBuilder.fromUri(remoteURI).userInfo(null).build(new Object[0]);
            }

            StaticUserAuthenticator authenticator = new StaticUserAuthenticator(remoteURI.getHost(), username, password);

            try {
               DefaultFileSystemConfigBuilder.getInstance().setUserAuthenticator(this.options, authenticator);
            } catch (FileSystemException var10) {
               LOG.error("Unexpected Exception", var10);
            }
         case NONE:
            break;
         default:
            issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.credentials.auth", Errors.REMOTE_07, new Object[]{connection.credentials.auth.getLabel()}));
      }

      if (remoteURI.getScheme() != null) {
         if (remoteURI.getScheme().equals("ftps")) {
            FtpsFileSystemConfigBuilder.getInstance().setFtpsMode(this.options, connection.ftpsMode.getMode());
            FtpsFileSystemConfigBuilder.getInstance().setDataChannelProtectionLevel(this.options, connection.ftpsDataChannelProtectionLevel.getLevel());
         }
      } else {
         issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_18, new Object[]{connection.remoteAddress}));
      }

      if (connection.protocol == Protocol.FTP && !URL_PATTERN_FTP.matcher(connection.remoteAddress).matches() || connection.protocol == Protocol.FTPS && !URL_PATTERN_FTPS.matcher(connection.remoteAddress).matches()) {
         issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_17, new Object[]{connection.remoteAddress, connection.protocol}));
      }

      if (issues.isEmpty()) {
         LOG.info("Connecting to {}", remoteURI);

         try {
            this.remoteDir = VFS.getManager().resolveFile(remoteURI.toString(), this.options);
            this.remoteDir.refresh();
            this.remoteDir.createFolder();
            this.remoteDir.getChildren();
         } catch (FileSystemException var9) {
            LOG.error(Errors.REMOTE_11.getMessage(), new Object[]{remoteURI, var9.getMessage(), var9});
            issues.add(context.createConfigIssue(REMOTE_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_11, new Object[]{remoteURI.toString(), var9.getMessage(), var9}));
         }
      }

   }

   protected void SFTPinitAndConnect(List issues, ConfigIssueContext context, RemoteConnection connection) {
      LOG.info("Starting connection to remote server");
      this.options = new FileSystemOptions();
      URI remoteURI = getURI(connection, issues, this.getContext());
      if (connection.credentials.knownHosts != null && !connection.credentials.knownHosts.isEmpty()) {
         this.knownHostsFile = new File(connection.credentials.knownHosts);
      } else {
         this.knownHostsFile = null;
      }

      this.sshClientRebuilder = new SSHClientRebuilder();
      DefaultConfig sshConfig = new DefaultConfig();
      sshConfig.setCompressionFactories(Arrays.asList(new DelayedZlibCompression.Factory(), new ZlibCompression.Factory(), new NoneCompression.Factory()));
      this.sshClient = new SSHClient(sshConfig);
      this.sshClientRebuilder.setConfig(sshConfig);
      if (connection.credentials.strictHostChecking) {
         if (this.knownHostsFile != null) {
            if (this.knownHostsFile.exists() && this.knownHostsFile.isFile() && this.knownHostsFile.canRead()) {
               try {
                  this.sshClient.loadKnownHosts(this.knownHostsFile);
                  this.sshClientRebuilder.setKnownHosts(this.knownHostsFile);
               } catch (IOException var20) {
                  issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.knownHosts", Errors.REMOTE_03, new Object[]{this.knownHostsFile}));
               }
            } else {
               issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.knownHosts", Errors.REMOTE_03, new Object[]{this.knownHostsFile}));
            }
         } else {
            issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.strictHostChecking", Errors.REMOTE_04, new Object[0]));
         }
      } else {
         this.sshClient.addHostKeyVerifier(new PromiscuousVerifier());
      }

      String username = this.resolveUsername(remoteURI, issues, context);
      this.sshClientRebuilder.setUsername(username);
      KeyProvider keyProvider = null;
      String password = null;

      try {
         switch (connection.credentials.auth) {
            case PRIVATE_KEY:
               if (keyProvider != null) {
                  ((KeyProvider)keyProvider).getPrivate();
               }
               break;
            case PASSWORD:
               password = this.resolvePassword(remoteURI, issues, context);
               this.sshClientRebuilder.setPassword(password);
         }
      } catch (IOException var19) {
         LOG.error(Errors.REMOTE_10.getMessage(), var19.getMessage(), var19);
         issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.privateKey", Errors.REMOTE_10, new Object[]{var19.getMessage(), var19}));
      }

      if (connection.protocol == Protocol.SFTP && !URL_PATTERN_SFTP.matcher(connection.remoteAddress).matches()) {
         issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_17, new Object[]{connection.remoteAddress, connection.protocol}));
      }

      if (issues.isEmpty()) {
         LOG.info("Connecting to {}", remoteURI);
         SFTPClientWrapper sftpClientWrapper = null;
         SFTPClient sftpClientRaw = null;

         try {
            try {
               this.sshClientRebuilder.setHostPort(remoteURI.getHost(), remoteURI.getPort());
               this.sshClient.connect(remoteURI.getHost(), remoteURI.getPort());
               switch (connection.credentials.auth) {
                  case PRIVATE_KEY:
                     this.sshClient.authPublickey(username, new KeyProvider[]{(KeyProvider)keyProvider});
                     break;
                  case PASSWORD:
                     this.sshClient.authPassword(username, password);
               }

               String remotePath = remoteURI.getPath().trim();
               if (remotePath.isEmpty()) {
                  remotePath = "/";
               }

               sftpClientRaw = this.sshClient.newSFTPClient();
               this.sshClientRebuilder.setConnectionTimeout(this.sshClient.getConnectTimeout());
               sftpClientWrapper = new SFTPClientWrapper(sftpClientRaw);
               this.sftpClient = new ChrootSFTPClient(sftpClientWrapper, remotePath, false, true, true);
               this.sftpClient.ls();
            } finally {
               this.closeConnections(sftpClientRaw, sftpClientWrapper);
            }
         } catch (IOException var18) {
            LOG.error(Errors.REMOTE_11.getMessage(), new Object[]{remoteURI, var18.getMessage(), var18});
            issues.add(context.createConfigIssue(REMOTE_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_11, new Object[]{remoteURI.toString(), var18.getMessage(), var18}));
         }
      }

   }

   private void closeConnections(SFTPClient sftpClientRaw, SFTPClientWrapper sftpClientWrapper) throws IOException {
      if (sftpClientRaw != null) {
         sftpClientRaw.close();
      }

      if (sftpClientWrapper != null) {
         sftpClientWrapper.close();
      }

   }

   protected static URI getURI(RemoteConnection connection, List issues, ConfigIssueContext context) {
      String uriString = connection.remoteAddress;
      uriString = RemoteConnector.sanitizeURI(uriString);

      URI uri;
      try {
         uri = new URI(uriString);
         if (connection.protocol != Protocol.FTP && connection.protocol != Protocol.FTPS) {
            if (connection.protocol == Protocol.SFTP) {
               if (uri.getPort() == -1) {
                  uri = UriBuilder.fromUri(uri).port(22).build(new Object[0]);
               }
            } else {
               issues.add(context.createConfigIssue(REMOTE_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_02, new Object[]{uriString}));
               uri = null;
            }
         } else if (uri.getPort() == -1) {
            uri = UriBuilder.fromUri(uri).port(21).build(new Object[0]);
         }
      } catch (URISyntaxException var6) {
         issues.add(context.createConfigIssue(REMOTE_GROUP.getLabel(), "connection.remoteAddress", Errors.REMOTE_01, new Object[]{uriString}));
         uri = null;
      }

      return uri;
   }

   protected String resolveCredential(CredentialValue credentialValue, String config, List issues, ConfigIssueContext context) {
      try {
         return credentialValue.get();
      } catch (StageException var6) {
         issues.add(context.createConfigIssue(CRED_GROUP.getLabel(), config, Errors.REMOTE_08, new Object[]{var6.toString()}));
         return null;
      }
   }

   protected String resolveUsername(URI remoteURI, List issues, ConfigIssueContext context) {
      String userInfo = remoteURI.getUserInfo();
      if (userInfo != null) {
         return userInfo.contains(":") ? userInfo.substring(0, userInfo.indexOf(":")) : userInfo;
      } else {
         return this.resolveCredential(this.connection.credentials.username, "connection.credentials.username", issues, context);
      }
   }

   protected String resolvePassword(URI remoteURI, List issues, ConfigIssueContext context) {
      String userInfo = remoteURI.getUserInfo();
      return userInfo != null && userInfo.contains(":") ? userInfo.substring(userInfo.indexOf(":") + 1) : this.resolveCredential(this.connection.credentials.password, "connection.credentials.password", issues, context);
   }

   static {
      REMOTE_GROUP = Groups.REMOTE;
      CRED_GROUP = Groups.CREDENTIALS;
      URL_PATTERN_FTP = Pattern.compile("(ftp://).*:?.*");
      URL_PATTERN_FTPS = Pattern.compile("(ftps://).*:?.*");
      URL_PATTERN_SFTP = Pattern.compile("(sftp://).*:?.*");
   }
}
