package com.streamsets.pipeline.lib.tls;

import com.google.common.base.Strings;
import com.streamsets.datacollector.security.KeyStoreBuilder;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.TrustManagerFactory;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TlsConfigBean {
   public static final String DEFAULT_KEY_MANAGER_ALGORITHM = "SunX509";
   private static final int DISPLAY_POSITION_OFFSET = 1000;
   private static final String[] MODERN_PROTOCOLS = new String[]{"TLSv1.2"};
   private static final String[] MODERN_CIPHER_SUITES = new String[]{"TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256", "TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256", "TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384", "TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384", "TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA256", "TLS_ECDHE_ECDSA_WITH_AES_128_CBC_SHA256", "TLS_ECDHE_RSA_WITH_AES_256_CBC_SHA384", "TLS_ECDHE_ECDSA_WITH_AES_256_CBC_SHA384"};
   private static final Logger LOG = LoggerFactory.getLogger(TlsConfigBean.class);
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use TLS",
      description = "Enable transport layer security for this stage.",
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean tlsEnabled;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Remote Keystore",
      description = "Use a keystore built from a specified private key and certificate chain instead of loading from a local file",
      displayPosition = 1015,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean useRemoteKeyStore;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      description = "The path to the keystore file.  Absolute path, or relative to the Data Collector resources directory.",
      label = "Keystore File",
      displayPosition = 1020,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)}
   )
   public String keyStoreFilePath;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      description = "Private key used in the keystore",
      label = "Private Key",
      displayPosition = 1030,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"true"}
)}
   )
   public CredentialValue privateKey;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      description = "Certificate chain used in the keystore",
      label = "Certificate Chain",
      displayPosition = 1040,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List<CredentialValue> certificateChain = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JKS",
      label = "Keystore Type",
      description = "The type of certificate/key scheme to use for the keystore.",
      displayPosition = 1060,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)}
   )
   @ValueChooserModel(KeyStoreTypeChooserValues.class)
   public KeyStoreType keyStoreType;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      description = "The password to the keystore file, if applicable.  Using a password is highly recommended for security reasons.",
      label = "Keystore Password",
      displayPosition = 1080,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)}
   )
   public CredentialValue keyStorePassword;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Keystore Key Algorithm",
      description = "The key manager algorithm to use with the keystore.",
      defaultValue = "SunX509",
      displayPosition = 1090,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public String keyStoreAlgorithm;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      description = "Use a truststore built from a specified private key and certificate chain instead of loading from a local file",
      label = "Use Remote Truststore",
      displayPosition = 1110,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean useRemoteTrustStore;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      description = "The path to the truststore file.  Absolute path, or relative to the Data Collector resources directory.",
      label = "Truststore File",
      displayPosition = 1120,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteTrustStore",
   triggeredByValues = {"false"}
)}
   )
   public String trustStoreFilePath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      description = "Trusted certificates used in the truststore",
      label = "Trusted Certificates",
      displayPosition = 1130,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteTrustStore",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List<CredentialValueBean> trustedCertificates;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JKS",
      label = "Truststore Type",
      description = "The type of certificate/key scheme to use for the truststore.",
      displayPosition = 1150,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteTrustStore",
   triggeredByValues = {"false"}
)}
   )
   @ValueChooserModel(KeyStoreTypeChooserValues.class)
   public KeyStoreType trustStoreType;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      description = "The password to the truststore file, if applicable.  Using a password is highly recommended for security reasons.",
      label = "Truststore Password",
      displayPosition = 1170,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "tlsEnabled",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteTrustStore",
   triggeredByValues = {"false"}
)}
   )
   public CredentialValue trustStorePassword;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Truststore Trust Algorithm",
      description = "The key manager algorithm to use with the truststore.",
      defaultValue = "SunX509",
      displayPosition = 1180,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public String trustStoreAlgorithm;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Default Protocols",
      description = "Use only modern TLS protocols (TLSv1.2).  This is highly recommended for security reasons, but can be overridden if special circumstances require it.",
      defaultValue = "true",
      displayPosition = 1300,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean useDefaultProtocols;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Transport Protocols",
      description = "The transport protocols to enable for connections (ex: TLSv1.2, TLSv1.1, etc.).",
      displayPosition = 1310,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useDefaultProtocols",
      triggeredByValue = {"false"}
   )
   public List protocols;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Default Cipher Suites",
      description = "Use only modern cipher suites.  This is highly recommended for security reasons, but can be overridden if special circumstances require it.",
      defaultValue = "true",
      displayPosition = 1350,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "tlsEnabled",
      triggeredByValue = {"true"}
   )
   public boolean useDefaultCiperSuites;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Cipher Suites",
      description = "The cipher suites for connections (ex: TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384, etc.).",
      displayPosition = 1360,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useDefaultCiperSuites",
      triggeredByValue = {"false"}
   )
   public List cipherSuites;
   public boolean pathRelativeToResourcesDir;
   private SSLContext sslContext;
   private KeyStore keyStore;
   private KeyStore trustStore;
   private String[] finalCipherSuites;
   private String[] finalProtocols;

   public TlsConfigBean() {
      this.keyStoreType = KeyStoreType.JKS;
      this.keyStorePassword = () -> {
         return "";
      };
      this.keyStoreAlgorithm = "SunX509";
      this.trustedCertificates = new ArrayList();
      this.trustStoreType = KeyStoreType.JKS;
      this.trustStoreAlgorithm = "SunX509";
      this.useDefaultProtocols = true;
      this.protocols = new LinkedList();
      this.useDefaultCiperSuites = true;
      this.cipherSuites = new LinkedList();
      this.pathRelativeToResourcesDir = true;
   }

   private Set getSupportedValuesFromSpecified(Collection supportedValues, Collection specifiedValues, String type) {
      Set returnSet = new HashSet();
      Set supportedSet = new HashSet(supportedValues);
      Iterator var6 = specifiedValues.iterator();

      while(var6.hasNext()) {
         String specified = (String)var6.next();
         if (supportedSet.contains(specified)) {
            returnSet.add(specified);
         } else if (LOG.isWarnEnabled()) {
            LOG.warn(String.format("%s %s was specified, but is not supported within the JVM; disabling", type, specified));
         }
      }

      return returnSet;
   }

   private static Path getFilePath(String resourcesDir, String path, boolean pathRelativeToResourcesDir) {
      if (Strings.isNullOrEmpty(path)) {
         return null;
      } else {
         Path p = Paths.get(path);
         return !p.isAbsolute() && pathRelativeToResourcesDir ? Paths.get(resourcesDir, path) : p;
      }
   }

   public boolean hasKeyStore() {
      return !Strings.isNullOrEmpty(this.keyStoreFilePath) || this.useRemoteKeyStore;
   }

   public boolean hasTrustStore() {
      return !Strings.isNullOrEmpty(this.trustStoreFilePath) || this.useRemoteTrustStore;
   }

   public boolean isEnabled() {
      return this.tlsEnabled;
   }

   public boolean isEitherStoreEnabled() {
      return this.hasKeyStore() || this.hasTrustStore();
   }

   public boolean isInitialized() {
      return this.sslContext != null;
   }

   protected SSLEngine createBaseSslEngine() {
      SSLEngine sslEngine = this.sslContext.createSSLEngine();
      sslEngine.setUseClientMode(false);
      sslEngine.setNeedClientAuth(false);
      return sslEngine;
   }

   public boolean init(Stage.Context context, String groupName, String configPrefix, List issues) {
      KeyManagerFactory keyStoreFactory = null;
      TrustManagerFactory trustStoreFactory = null;
      if (this.isEnabled() && !this.isEitherStoreEnabled()) {
         issues.add(context.createConfigIssue(groupName, configPrefix + "tlsEnabled", TlsConfigErrors.TLS_05, new Object[0]));
         return false;
      } else {
         if (this.hasKeyStore()) {
            keyStoreFactory = this.initializeKeyStore(context, groupName, configPrefix, issues);
            if (keyStoreFactory == null) {
               return false;
            }
         }

         if (this.hasTrustStore()) {
            trustStoreFactory = this.initializeTrustStore(context, groupName, configPrefix, issues);
            if (trustStoreFactory == null) {
               return false;
            }
         }

         try {
            this.sslContext = SSLContext.getInstance("TLS");
            this.sslContext.init(keyStoreFactory != null ? keyStoreFactory.getKeyManagers() : null, trustStoreFactory != null ? trustStoreFactory.getTrustManagers() : null, null);
         } catch (NoSuchAlgorithmException | KeyManagementException var8) {
            this.sslContext = null;
            issues.add(context.createConfigIssue(groupName, "trustStoreFilePath", TlsConfigErrors.TLS_51, new Object[]{var8.getMessage(), var8}));
            return false;
         }

         SSLEngine sslEngine = this.createBaseSslEngine();
         this.finalCipherSuites = this.determineFinalCipherSuites(sslEngine);
         this.finalProtocols = this.determineFinalProtocols(sslEngine);
         return true;
      }
   }

   public @NotNull String[] getFinalCipherSuites() {
      return this.finalCipherSuites;
   }

   private @NotNull String[] determineFinalCipherSuites(SSLEngine sslEngine) {
      Set filteredCipherSuites;
      if (this.useDefaultCiperSuites) {
         filteredCipherSuites = this.getSupportedValuesFromSpecified(Arrays.asList(sslEngine.getSupportedCipherSuites()), Arrays.asList(MODERN_CIPHER_SUITES), "Cipher suite");
      } else {
         filteredCipherSuites = this.getSupportedValuesFromSpecified(Arrays.asList(sslEngine.getSupportedCipherSuites()), this.cipherSuites, "Cipher suite");
      }

      return (String[])filteredCipherSuites.toArray(new String[0]);
   }

   public @NotNull String[] getFinalProtocols() {
      return this.finalProtocols;
   }

   private @NotNull String[] determineFinalProtocols(SSLEngine sslEngine) {
      Set filteredProtocols;
      if (this.useDefaultProtocols) {
         filteredProtocols = this.getSupportedValuesFromSpecified(Arrays.asList(sslEngine.getSupportedProtocols()), Arrays.asList(MODERN_PROTOCOLS), "Protocol");
      } else {
         filteredProtocols = this.getSupportedValuesFromSpecified(Arrays.asList(sslEngine.getSupportedProtocols()), this.protocols, "Protocol");
      }

      return (String[])filteredProtocols.toArray(new String[0]);
   }

   private KeyManagerFactory initializeKeyStore(Stage.Context context, String groupName, String configPrefix, List issues) {
      if (this.useRemoteKeyStore) {
         if (this.certificateChain.isEmpty()) {
            issues.add(context.createConfigIssue(groupName, configPrefix + "certificateChain", TlsConfigErrors.TLS_60, new Object[0]));
         } else {
            this.keyStore = (new KeyStoreBuilder()).addCertificatePem(((CredentialValueBean)this.certificateChain.get(0)).get()).addPrivateKey(this.privateKey.get(), "", (List)this.certificateChain.stream().map(CredentialValue::get).collect(Collectors.toList())).build();
         }
      } else {
         Path keyStorePath = getFilePath(context.getResourcesDirectory(), this.keyStoreFilePath, this.pathRelativeToResourcesDir);
         this.keyStore = initializeKeyStoreFromConfig(context, groupName, configPrefix, issues, keyStorePath, this.keyStorePassword, this.keyStoreType, "Key");
      }

      if (this.keyStore == null) {
         return null;
      } else {
         KeyManagerFactory kmf;
         try {
            kmf = KeyManagerFactory.getInstance(this.keyStoreAlgorithm);
         } catch (NoSuchAlgorithmException var8) {
            issues.add(context.createConfigIssue(groupName, configPrefix + "keyStoreAlgorithm", TlsConfigErrors.TLS_22, new Object[]{this.keyStoreAlgorithm, var8.getMessage(), var8}));
            return null;
         }

         try {
            kmf.init(this.keyStore, getPasswordChars(this.keyStorePassword.get()));
            return kmf;
         } catch (NoSuchAlgorithmException | UnrecoverableKeyException | StageException | KeyStoreException var7) {
            issues.add(context.createConfigIssue(groupName, configPrefix + "keyStoreFilePath", TlsConfigErrors.TLS_23, new Object[]{var7.getMessage(), var7}));
            return null;
         }
      }
   }

   private TrustManagerFactory initializeTrustStore(Stage.Context context, String groupName, String configPrefix, List issues) {
      if (this.useRemoteTrustStore) {
         KeyStoreBuilder builder = new KeyStoreBuilder();
         this.trustedCertificates.forEach((cert) -> {
            builder.addCertificatePem(cert.get());
         });
         this.trustStore = builder.build();
      } else {
         Path trustStorePath = getFilePath(context.getResourcesDirectory(), this.trustStoreFilePath, this.pathRelativeToResourcesDir);
         this.trustStore = initializeKeyStoreFromConfig(context, groupName, configPrefix, issues, trustStorePath, this.trustStorePassword, this.trustStoreType, "Trust");
      }

      if (this.trustStore == null) {
         return null;
      } else {
         TrustManagerFactory tmf;
         try {
            tmf = TrustManagerFactory.getInstance(this.trustStoreAlgorithm);
         } catch (NoSuchAlgorithmException var8) {
            issues.add(context.createConfigIssue(groupName, configPrefix + "trustStoreAlgorithm", TlsConfigErrors.TLS_50, new Object[]{this.trustStoreAlgorithm, var8.getMessage(), var8}));
            return null;
         }

         try {
            tmf.init(this.trustStore);
            return tmf;
         } catch (KeyStoreException var7) {
            issues.add(context.createConfigIssue(groupName, configPrefix + "trustStoreFilePath", TlsConfigErrors.TLS_51, new Object[]{var7.getMessage(), var7}));
            return null;
         }
      }
   }

   public boolean isClientMode() {
      return this.hasTrustStore() && !this.hasKeyStore();
   }

   public KeyStore getKeyStore() {
      return this.keyStore;
   }

   public KeyStore getTrustStore() {
      return this.trustStore;
   }

   public SSLContext getSslContext() {
      return this.sslContext;
   }

   public SSLEngine createSslEngine() {
      SSLEngine sslEngine = this.createBaseSslEngine();
      sslEngine.setEnabledProtocols(this.getFinalProtocols());
      sslEngine.setEnabledCipherSuites(this.getFinalCipherSuites());
      sslEngine.setEnableSessionCreation(true);
      sslEngine.setUseClientMode(this.isClientMode());
      return sslEngine;
   }

   private static KeyStore initializeKeyStoreFromConfig(Stage.Context context, String groupName, String configPrefix, List issues, Path keyStorePath, CredentialValue password, KeyStoreType type, String storeCategory) {
      if (keyStorePath.toString().contains(" ")) {
         issues.add(context.createConfigIssue(groupName, configPrefix + storeCategory.toLowerCase() + "StoreFilePath", TlsConfigErrors.TLS_02, new Object[]{keyStorePath, storeCategory.toLowerCase()}));
         return null;
      } else if (!keyStorePath.toFile().exists()) {
         issues.add(context.createConfigIssue(groupName, configPrefix + storeCategory.toLowerCase() + "StoreFilePath", TlsConfigErrors.TLS_01, new Object[]{storeCategory.toLowerCase(), keyStorePath}));
         return null;
      } else {
         KeyStore ks;
         try {
            ks = KeyStore.getInstance(type.getJavaValue());
         } catch (KeyStoreException var13) {
            issues.add(context.createConfigIssue(groupName, configPrefix + storeCategory.toLowerCase() + "StoreType", TlsConfigErrors.TLS_20, new Object[]{storeCategory.toLowerCase(), var13.getMessage(), var13}));
            return null;
         }

         try {
            InputStream keyStoreIs = Files.newInputStream(keyStorePath);

            try {
               ks.load(keyStoreIs, getPasswordChars(password.get()));
            } catch (Throwable var14) {
               if (keyStoreIs != null) {
                  try {
                     keyStoreIs.close();
                  } catch (Throwable var12) {
                     var14.addSuppressed(var12);
                  }
               }

               throw var14;
            }

            if (keyStoreIs != null) {
               keyStoreIs.close();
            }

            return ks;
         } catch (NoSuchAlgorithmException | CertificateException | StageException | IOException var15) {
            issues.add(context.createConfigIssue(groupName, configPrefix + storeCategory.toLowerCase() + "StoreFilePath", TlsConfigErrors.TLS_21, new Object[]{storeCategory.toLowerCase(), keyStorePath, var15.getMessage(), var15}));
            return null;
         }
      }
   }

   private static char[] getPasswordChars(String password) {
      return Strings.isNullOrEmpty(password) ? new char[0] : password.toCharArray();
   }
}
