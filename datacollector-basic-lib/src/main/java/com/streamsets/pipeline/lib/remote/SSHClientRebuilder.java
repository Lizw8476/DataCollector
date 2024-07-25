package com.streamsets.pipeline.lib.remote;

import java.io.File;
import java.io.IOException;
import javax.net.SocketFactory;
import net.schmizz.sshj.Config;
import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;
import net.schmizz.sshj.userauth.keyprovider.KeyProvider;
import net.schmizz.sshj.userauth.password.PasswordFinder;
import net.schmizz.sshj.userauth.password.PasswordUtils;

class SSHClientRebuilder {
   private Config config;
   private File knownHosts;
   private String keyLocation;
   private String keyPlainText;
   private String keyPassphrase;
   private String hostname;
   private int port;
   private String username;
   private String password;
   private int socketTimeout;
   private int connectionTimeout;
   private SocketFactory socketFactory;

   public SSHClient build() throws IOException {
      SSHClient sshClient = new SSHClient(this.config);
      sshClient.setSocketFactory(this.socketFactory);
      if (this.knownHosts != null) {
         sshClient.loadKnownHosts(this.knownHosts);
      } else {
         sshClient.addHostKeyVerifier(new PromiscuousVerifier());
      }

      KeyProvider keyProvider = null;
      if (this.password == null) {
         if (this.keyLocation != null) {
            if (this.keyPassphrase != null) {
               keyProvider = sshClient.loadKeys(this.keyLocation, this.keyPassphrase);
            } else {
               keyProvider = sshClient.loadKeys(this.keyLocation);
            }
         } else if (this.keyPassphrase != null) {
            keyProvider = sshClient.loadKeys(this.keyPlainText, null, PasswordUtils.createOneOff(this.keyPassphrase.toCharArray()));
         } else {
            keyProvider = sshClient.loadKeys(this.keyPlainText, null, null);
         }
      }

      sshClient.connect(this.hostname, this.port);
      if (this.password == null) {
         sshClient.authPublickey(this.username, new KeyProvider[]{keyProvider});
      } else {
         sshClient.authPassword(this.username, this.password);
      }

      sshClient.setTimeout(this.socketTimeout * 1000);
      sshClient.setConnectTimeout(this.connectionTimeout * 1000);
      return sshClient;
   }

   public void setConfig(Config config) {
      this.config = config;
   }

   public void setSocketFactory(SocketFactory socketFactory) {
      this.socketFactory = socketFactory;
   }

   public void setKnownHosts(File knownHosts) {
      this.knownHosts = knownHosts;
   }

   public void setKeyLocation(String keyLocation) {
      this.keyLocation = keyLocation;
   }

   public void setKeyPlainText(String keyPlainText) {
      this.keyPlainText = keyPlainText;
   }

   public void setKeyPassphrase(String keyPassphrase) {
      this.keyPassphrase = keyPassphrase;
   }

   public void setHostPort(String hostname, int port) {
      this.hostname = hostname;
      this.port = port;
   }

   public void setUsername(String username) {
      this.username = username;
   }

   public void setPassword(String password) {
      this.password = password;
   }

   public void setSocketTimeout(int socketTimeout) {
      this.socketTimeout = socketTimeout;
   }

   public void setConnectionTimeout(int connectionTimeout) {
      this.connectionTimeout = connectionTimeout;
   }
}
