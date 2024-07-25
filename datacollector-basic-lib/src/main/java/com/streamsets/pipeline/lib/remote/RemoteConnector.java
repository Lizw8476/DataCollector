package com.streamsets.pipeline.lib.remote;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigIssueContext;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.connection.remote.Protocol;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import javax.ws.rs.core.UriBuilder;
import org.jetbrains.annotations.NotNull;

public abstract class RemoteConnector {
   protected static final int DEFAULT_SELF_RECOVERY_TRIES = 10;
   protected static final int SELF_RECOVERY_TRIES_WAIT_TIME = 5000;
   protected static final int INIT_CONNECTION_TRIES_PREVIEW = 1;
   protected static final int INIT_CONNECTION_TRIES = 5;
   protected static final int INIT_CONNECTION_WAIT_TIME = 1000;
   @VisibleForTesting
   public static int selfRecoveryTries = 10;
   protected static final String CONF_PREFIX = "conf.remoteConfig.";
   protected static final String CONF_CONNECTION_PREFIX = "conf.remoteConfig.connection.";
   private static final String USER_INFO_SEPARATOR = ":";
   protected RemoteConfigBean remoteConfig;
   private boolean isPreview = false;

   protected RemoteConnector(RemoteConfigBean remoteConfig) {
      this.remoteConfig = remoteConfig;
   }

   private boolean isPreview() {
      return this.isPreview;
   }

   private void setIsPreview(boolean isPreview) {
      this.isPreview = isPreview;
   }

   public static URI getURI(RemoteConfigBean config, List issues, ConfigIssueContext context, Label group) {
      String uriString = sanitizeURI(config.connection.remoteAddress);

      URI uri;
      try {
         uri = new URI(uriString);
         if (config.connection.protocol != Protocol.FTP && config.connection.protocol != Protocol.FTPS) {
            if (config.connection.protocol == Protocol.SFTP) {
               if (!uri.getScheme().toUpperCase().equals(config.connection.protocol.getLabel())) {
                  issues.add(context.createConfigIssue(group.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_21, new Object[]{uriString}));
                  uri = null;
               } else if (uri.getPort() == -1) {
                  uri = UriBuilder.fromUri(uri).port(22).build(new Object[0]);
               }
            } else {
               issues.add(context.createConfigIssue(group.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_02, new Object[]{uriString}));
               uri = null;
            }
         } else if (!uri.getScheme().toUpperCase().equals(config.connection.protocol.getLabel())) {
            issues.add(context.createConfigIssue(group.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_21, new Object[]{uriString}));
            uri = null;
         } else if (uri.getPort() == -1) {
            uri = UriBuilder.fromUri(uri).port(21).build(new Object[0]);
         }
      } catch (URISyntaxException var7) {
         issues.add(context.createConfigIssue(group.getLabel(), "conf.remoteConfig.connection.remoteAddress", Errors.REMOTE_01, new Object[]{uriString}));
         uri = null;
      }

      return uri;
   }

   static @NotNull String sanitizeURI(String uriString) {
      StringBuilder sb = new StringBuilder();
      boolean doneFirstAt = false;

      for(int i = uriString.length() - 1; i >= 0; --i) {
         char c = uriString.charAt(i);
         if (c == '@') {
            if (doneFirstAt) {
               sb.insert(0, "%40");
            } else {
               sb.insert(0, '@');
               doneFirstAt = true;
            }
         } else {
            sb.insert(0, c);
         }
      }

      uriString = sb.toString();
      return uriString;
   }

   protected String resolveCredential(CredentialValue credentialValue, String config, List issues, ConfigIssueContext context, Label group) {
      try {
         return credentialValue.get();
      } catch (StageException var7) {
         issues.add(context.createConfigIssue(group.getLabel(), config, Errors.REMOTE_08, new Object[]{var7.toString()}));
         return null;
      }
   }

   protected String resolveUsername(URI remoteURI, List issues, ConfigIssueContext context, Label group) {
      String userInfo = remoteURI.getUserInfo();
      if (userInfo != null) {
         return userInfo.contains(":") ? userInfo.substring(0, userInfo.indexOf(":")) : userInfo;
      } else {
         return this.resolveCredential(this.remoteConfig.connection.credentials.username, "conf.remoteConfig.username", issues, context, group);
      }
   }

   protected String resolvePassword(URI remoteURI, List issues, ConfigIssueContext context, Label group) {
      String userInfo = remoteURI.getUserInfo();
      return userInfo != null && userInfo.contains(":") ? userInfo.substring(userInfo.indexOf(":") + 1) : this.resolveCredential(this.remoteConfig.connection.credentials.password, "conf.remoteConfig.password", issues, context, group);
   }

   protected void initAndConnect(List issues, Stage.Context context, URI remoteURI, Label remoteGroup, Label credGroup) {
      this.setIsPreview(context.isPreview());
      this.initAndConnect(issues, (ConfigIssueContext)context, remoteURI, remoteGroup, credGroup);
   }

   protected abstract void initAndConnect(List var1, ConfigIssueContext var2, URI var3, Label var4, Label var5);

   protected abstract void verifyAndReconnect() throws StageException;

   public abstract void close() throws IOException;

   public int getInitConnectionTries() {
      return this.isPreview() ? 1 : 5;
   }
}
