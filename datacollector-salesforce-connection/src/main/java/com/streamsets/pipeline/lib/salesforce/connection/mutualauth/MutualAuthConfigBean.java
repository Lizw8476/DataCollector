package com.streamsets.pipeline.lib.salesforce.connection.mutualauth;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.tls.KeyStoreType;
import com.streamsets.pipeline.lib.tls.KeyStoreTypeChooserValues;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MutualAuthConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(MutualAuthConfigBean.class);
   @ConfigDef(
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Use Mutual Authentication",
      description = "If enabled, you must configure Salesforce for Mutual Authentication",
      displayPosition = 500,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean useMutualAuth = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Remote Keystore",
      description = "Use a keystore built from a specified private key and certificate chain instead of loading from a local file",
      displayPosition = 505,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "useMutualAuth",
      triggeredByValue = {"true"}
   )
   public boolean useRemoteKeyStore;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Keystore File",
      description = "The path to the keystore file.  Absolute path, or relative to the Data Collector resources directory.",
      displayPosition = 510,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "useMutualAuth",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)},
      group = "ADVANCED"
   )
   public String keyStoreFilePath = "";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      description = "Private key used in the keystore",
      label = "Private Key",
      displayPosition = 520,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useMutualAuth",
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
      displayPosition = 530,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useMutualAuth",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List certificateChain = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JKS",
      label = "Keystore Type",
      description = "The type of certificate/key scheme to use for the key tore.",
      displayPosition = 540,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "useMutualAuth",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)},
      group = "ADVANCED"
   )
   @ValueChooserModel(KeyStoreTypeChooserValues.class)
   public KeyStoreType keyStoreType;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Keystore Password",
      description = "The password to the keystore file, if applicable.  Using a password is highly recommended for security reasons.",
      displayPosition = 550,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "useMutualAuth",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "useRemoteKeyStore",
   triggeredByValues = {"false"}
)},
      group = "ADVANCED"
   )
   public CredentialValue keyStorePassword;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Keystore Key Algorithm",
      description = "The key manager algorithm to use with the keystore.",
      defaultValue = "SunX509",
      displayPosition = 560,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "useMutualAuth",
      triggeredByValue = {"true"},
      group = "ADVANCED"
   )
   public String keyStoreAlgorithm;
   private TlsConfigBean underlyingConfig;

   public MutualAuthConfigBean() {
      this.keyStoreType = KeyStoreType.JKS;
      this.keyStorePassword = () -> {
         return "";
      };
      this.keyStoreAlgorithm = "SunX509";
   }

   public void init(Stage.Context context, String prefix, List issues) {
      this.underlyingConfig = new TlsConfigBean();
      this.underlyingConfig.tlsEnabled = true;
      if (this.useMutualAuth) {
         this.underlyingConfig.keyStorePassword = this.keyStorePassword;
         this.underlyingConfig.keyStoreFilePath = this.keyStoreFilePath;
         this.underlyingConfig.useRemoteKeyStore = this.useRemoteKeyStore;
         this.underlyingConfig.privateKey = this.privateKey;
         this.underlyingConfig.certificateChain = this.certificateChain;
         this.underlyingConfig.keyStoreAlgorithm = this.keyStoreAlgorithm;
         this.underlyingConfig.keyStoreType = this.keyStoreType;
         this.underlyingConfig.init(context, "TLS", prefix, issues);
         LOG.debug("Initialized Mutual Authentication config with {} keystore file {}", this.underlyingConfig.keyStoreType, this.underlyingConfig.keyStoreFilePath);
      }

   }

   public TlsConfigBean getUnderlyingConfig() {
      return this.underlyingConfig;
   }
}
