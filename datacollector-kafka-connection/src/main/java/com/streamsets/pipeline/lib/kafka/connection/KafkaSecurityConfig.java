package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.ConfigDef.Upload;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.List;

public class KafkaSecurityConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Security Option",
      description = "Authentication and encryption option used to connect to the Kafka brokers",
      defaultValue = "PLAINTEXT",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(KafkaSecurityOptionsChooserValues.class)
   public KafkaSecurityOptions securityOption;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "GSSAPI",
      label = "SASL Mechanism",
      description = "SASL mechanism to use",
      displayPosition = 15,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SASL_PLAINTEXT", "SASL_SSL"}
)},
      group = "#0"
   )
   @ValueChooserModel(SaslMechanismsChooserValues.class)
   public SaslMechanisms saslMechanism;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Kerberos Service Name",
      description = "Kerberos service principal name that the Kafka brokers run as",
      defaultValue = "",
      displayPosition = 20,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SASL_PLAINTEXT", "SASL_SSL"}
), @Dependency(
   configName = "saslMechanism",
   triggeredByValues = {"GSSAPI"}
)},
      group = "#0"
   )
   public String kerberosServiceName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Provide Keytab at Runtime",
      description = "Use a unique Kerberos keytab and principal for this stage to securely connect to Kafka through Kerberos. Overrides the default Kerberos keytab and principal configured for the Data Collector installation.",
      displayPosition = 25,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SASL_PLAINTEXT", "SASL_SSL"}
), @Dependency(
   configName = "saslMechanism",
   triggeredByValues = {"GSSAPI"}
)},
      group = "#0"
   )
   public boolean provideKeytab;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Runtime Keytab",
      description = "Base64 encoded keytab to use for this stage. Paste the contents of the base64 encoded keytab, or use a credential function to retrieve the base64 keytab from a credential store.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SASL_PLAINTEXT", "SASL_SSL"}
), @Dependency(
   configName = "provideKeytab",
   triggeredByValues = {"true"}
)},
      group = "#0",
      upload = Upload.BASE64
   )
   public CredentialValue userKeytab;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "user/host@REALM",
      label = "Runtime Principal",
      description = "Kerberos service principal to use for this stage.",
      displayPosition = 35,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SASL_PLAINTEXT", "SASL_SSL"}
), @Dependency(
   configName = "provideKeytab",
   triggeredByValues = {"true"}
)},
      group = "#0"
   )
   public String userPrincipal;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Truststore Type",
      description = "Type of the truststore",
      defaultValue = "JKS",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH", "SASL_SSL"}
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
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH", "SASL_SSL"}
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
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH", "SASL_SSL"}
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
      displayPosition = 55,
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
      displayPosition = 60,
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
      displayPosition = 65,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL_AUTH"}
)},
      group = "#0"
   )
   public CredentialValue keystorePassword;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Key Password",
      description = "Password for the key in the keystore",
      defaultValue = "",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL_AUTH"}
)},
      group = "#0"
   )
   public CredentialValue keyPassword;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Enabled Protocols",
      description = "Comma separated list of protocols enabled for SSL connections",
      defaultValue = "TLSv1.2",
      displayPosition = 75,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"SSL", "SSL_AUTH", "SASL_SSL"}
)},
      group = "#0"
   )
   public String enabledProtocols;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Custom Security Properties",
      description = "Add custom security properties",
      defaultValue = "[]",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "securityOption",
   triggeredByValues = {"CUSTOM"}
)},
      group = "#0"
   )
   @ListBeanModel
   public List customSecurityProperties = new ArrayList();
}
