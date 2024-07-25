package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.function.BiConsumer;

public class SchemaRegistrySecurityConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Schema Registry Security Option",
      description = "Authentication and encryption option used to connect to the Schema Registry",
      defaultValue = "PLAINTEXT",
      displayPosition = 421,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(SchemaRegistrySecurityOptionsChooserValues.class)
   public SchemaRegistrySecurityOptions securityOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Truststore Type",
      description = "Type of the truststore",
      defaultValue = "JKS",
      displayPosition = 422,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH"}
)},
      group = "#0"
   )
   @ValueChooserModel(KeystoreTypesChooserValues.class)
   public KeystoreTypes truststoreType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Truststore File",
      description = "Absolute path to the truststore file",
      defaultValue = "",
      displayPosition = 423,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH"}
)},
      group = "#0"
   )
   public String truststoreFile;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Truststore Password",
      description = "Password for the truststore file",
      defaultValue = "",
      displayPosition = 424,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH"}
)},
      group = "#0"
   )
   public CredentialValue truststorePassword;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Keystore Type",
      description = "Type of the keystore",
      defaultValue = "JKS",
      displayPosition = 425,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL_AUTH"}
)},
      group = "#0"
   )
   @ValueChooserModel(KeystoreTypesChooserValues.class)
   public KeystoreTypes keystoreType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Keystore File",
      description = "",
      defaultValue = "",
      displayPosition = 426,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL_AUTH"}
)},
      group = "#0"
   )
   public String keystoreFile;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Keystore Password",
      description = "Password for the keystore file",
      defaultValue = "",
      displayPosition = 427,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL_AUTH"}
)},
      group = "#0"
   )
   public CredentialValue keystorePassword;

   public void putInto(BiConsumer putter) {
      switch (this.securityOption) {
         case SSL_AUTH:
            putter.accept("schema.registry.ssl.keystore.type", this.keystoreType.toString());
            putter.accept("schema.registry.ssl.keystore.location", this.keystoreFile);
            putter.accept("schema.registry.ssl.keystore.password", this.keystorePassword.get());
         case SSL:
            putter.accept("schema.registry.ssl.truststore.type", this.truststoreType.toString());
            putter.accept("schema.registry.ssl.truststore.location", this.truststoreFile);
            putter.accept("schema.registry.ssl.truststore.password", this.truststorePassword.get());
         default:
      }
   }
}
