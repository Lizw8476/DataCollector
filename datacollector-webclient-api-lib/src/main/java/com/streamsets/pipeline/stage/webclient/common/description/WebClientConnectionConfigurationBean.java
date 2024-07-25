package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.webclient.common.constant.ConfigurationDefaults;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientConnectionConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import com.streamsets.pipeline.stage.webclient.common.domain.AuthenticationSchemeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.AuthenticationSchemeValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.DataInterchangePatternValues;
import com.streamsets.pipeline.stage.webclient.common.domain.DataInterchangePatternValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreLocationValues;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreLocationValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreManagement;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreManagementChooserValues;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreTypeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreTypeValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.OAuth2GrantTypeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.OAuth2GrantTypeValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.SigningAlgorithmValues;
import com.streamsets.pipeline.stage.webclient.common.domain.SigningAlgorithmValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreLocationValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreLocationValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreTypeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreTypeValuesChooser;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class WebClientConnectionConfigurationBean implements WebClientInitialization, WebClientConnectionConfiguration {
   @ConfigDef(
      defaultValue = "None",
      description = "Authentication scheme to access the requested resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Connection",
      label = "Authentication Scheme",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(AuthenticationSchemeValuesChooser.class)
   public AuthenticationSchemeValues authenticationScheme;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "User to access the requested resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2000,
      group = "Connection",
      label = "User",
      required = true,
      triggeredByValue = {"Basic", "Digest"},
      type = Type.CREDENTIAL
   )
   public CredentialValue user;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "Password to access the requested resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2010,
      group = "Connection",
      label = "Password",
      required = true,
      type = Type.CREDENTIAL,
      triggeredByValue = {"Basic", "Digest"}
   )
   public CredentialValue password;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "Token to access the requested resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2000,
      group = "Connection",
      label = "Token",
      required = true,
      type = Type.CREDENTIAL,
      triggeredByValue = {"Bearer"}
   )
   public CredentialValue bearerToken;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "Consumer key",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2000,
      group = "Connection",
      label = "Consumer Key",
      required = true,
      triggeredByValue = {"OAuth1"},
      type = Type.CREDENTIAL
   )
   public CredentialValue consumerKey;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "Consumer secret.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2010,
      group = "Connection",
      label = "Consumer Secret",
      required = true,
      triggeredByValue = {"OAuth1"},
      type = Type.CREDENTIAL
   )
   public CredentialValue consumerSecret;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "Access token.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2020,
      group = "Connection",
      label = "Access Token",
      required = true,
      triggeredByValue = {"OAuth1"},
      type = Type.CREDENTIAL
   )
   public CredentialValue accessToken;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "authenticationScheme",
      description = "Access secret.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2030,
      group = "Connection",
      label = "Access Secret",
      required = true,
      triggeredByValue = {"OAuth1"},
      type = Type.CREDENTIAL
   )
   public CredentialValue accessSecret;
   @ConfigDef(
      defaultValue = "ClientCredentials",
      dependsOn = "authenticationScheme",
      description = "Way to get the access token.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2000,
      group = "Connection",
      label = "Grant Type",
      required = true,
      triggeredByValue = {"OAuth2"},
      type = Type.MODEL
   )
   @ValueChooserModel(OAuth2GrantTypeValuesChooser.class)
   public OAuth2GrantTypeValues grantType;
   @ConfigDef(
      defaultValue = "https://",
      dependsOn = "authenticationScheme",
      description = "Endpoint to get an access token.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2010,
      group = "Connection",
      label = "Token Endpoint",
      required = true,
      triggeredByValue = {"OAuth2"},
      type = Type.STRING
   )
   public String tokenEndpoint;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"ClientCredentials"}
)},
      description = "Authentication client identifier.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2020,
      group = "Connection",
      label = "Client ID",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue clientId;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"ClientCredentials"}
)},
      description = "Authentication client secret.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2030,
      group = "Connection",
      label = "Client Secret",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue clientSecret;
   @ConfigDef(
      defaultValue = "NONE",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"AccessToken"}
)},
      description = "Algorithm to use to sign the access token.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2040,
      group = "Connection",
      label = "Signing Algorithm",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(SigningAlgorithmValuesChooser.class)
   public SigningAlgorithmValues signingAlgorithm;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"AccessToken"}
), @Dependency(
   configName = "signingAlgorithm",
   triggeredByValues = {"ES256", "ES384", "ES512", "HS256", "HS384", "HS512", "PS256", "PS384", "PS512", "RS256", "RS384", "RS512"}
)},
      description = "Base64 encoded key for signing the access token.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2050,
      group = "Connection",
      label = "Signing Key",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue signingKey;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"AccessToken"}
)},
      description = "JSON-formatted headers to use in the access token request.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2060,
      elDefs = {TimeEL.class, TimeNowEL.class, TimeUnitEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "Connection",
      label = "Token Headers",
      required = false,
      type = Type.STRING
   )
   public String tokenHeaders;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"AccessToken"}
)},
      description = "JSON-formatted claims to use in the access token request.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2070,
      elDefs = {TimeEL.class, TimeNowEL.class, TimeUnitEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "Connection",
      label = "Token Claims",
      required = true,
      type = Type.STRING
   )
   public String tokenClaims;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"OwnerCredentials"}
)},
      description = "User of the resource owner that can grant access to this resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2080,
      group = "Connection",
      label = "Owner User",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue ownerUser;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"OwnerCredentials"}
)},
      description = "Password of the resource owner that can grant access to this resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2090,
      group = "Connection",
      label = "Owner Password",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue ownerPassword;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"OwnerCredentials"}
)},
      description = "Client identifier of the resource owner that can grant access to this resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2100,
      group = "Connection",
      label = "Owner Client ID",
      required = false,
      type = Type.CREDENTIAL
   )
   public CredentialValue ownerClientId;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "authenticationScheme",
   triggeredByValues = {"OAuth2"}
), @Dependency(
   configName = "grantType",
   triggeredByValues = {"OwnerCredentials"}
)},
      description = "Client secret of the resource owner that can grant access to this resource.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2110,
      group = "Connection",
      label = "Owner Client Secret",
      required = false,
      type = Type.CREDENTIAL
   )
   public CredentialValue ownerClientSecret;
   @ConfigDef(
      defaultValue = "[]",
      dependsOn = "authenticationScheme",
      description = "Additional parameters to send the token endpoint when requesting a token.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2120,
      group = "Connection",
      label = "Additional Parameters",
      required = false,
      triggeredByValue = {"OAuth2"},
      type = Type.MODEL
   )
   @ListBeanModel
   public List additionalParameters;
   @ConfigDef(
      defaultValue = "OneStep",
      description = "Determines whether gathered data is read from the same request or not.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 2500,
      group = "Connection",
      label = "Data Interchange Pattern",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(DataInterchangePatternValuesChooser.class)
   public DataInterchangePatternValues dataInterchangePattern;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Keystore Management",
      description = "Authentication and encryption option used to connect to the HTTP server.",
      defaultValue = "AUTOMATIC",
      displayPosition = 3000,
      displayMode = DisplayMode.ADVANCED,
      group = "Connection"
   )
   @ValueChooserModel(KeyStoreManagementChooserValues.class)
   public KeyStoreManagement keyStoreManagement;
   @ConfigDef(
      defaultValue = "Local",
      description = "Whether load keystore from local file or from provided key and certificate chain.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3010,
      group = "Connection",
      label = "Keystore Location",
      required = true,
      triggeredByValue = {""},
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
)},
      type = Type.MODEL
   )
   @ValueChooserModel(KeyStoreLocationValuesChooser.class)
   public KeyStoreLocationValues tlsKeyStoreLocation;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsKeyStoreLocation",
   triggeredByValues = {"Local"}
)},
      description = "Keystore file path.  Either absolute or relative to Data Collector resources folder.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3020,
      group = "Connection",
      label = "Keystore File",
      required = true,
      type = Type.STRING
   )
   public String tlsKeyStoreFile;
   @ConfigDef(
      defaultValue = "JKS",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsKeyStoreLocation",
   triggeredByValues = {"Local"}
)},
      description = "Type of certificate/key scheme to use for the keystore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3030,
      group = "Connection",
      label = "Keystore Type",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(KeyStoreTypeValuesChooser.class)
   public KeyStoreTypeValues tlsKeyStoreType;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsKeyStoreLocation",
   triggeredByValues = {"Local"}
)},
      description = "Keystore file password.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3040,
      group = "Connection",
      label = "Keystore Password",
      required = false,
      type = Type.CREDENTIAL
   )
   public CredentialValue tlsKeyStorePassword;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsKeyStoreLocation",
   triggeredByValues = {"Remote"}
)},
      description = "Private key used in the keystore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3020,
      group = "Connection",
      label = "Private Key",
      required = true,
      type = Type.CREDENTIAL
   )
   public CredentialValue tlsKeyStorePrivateKey;
   @ConfigDef(
      defaultValue = "[]",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsKeyStoreLocation",
   triggeredByValues = {"Remote"}
)},
      description = "Certificate chain used in the keystore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3030,
      group = "Connection",
      label = "Certificate Chain",
      required = true,
      type = Type.MODEL
   )
   @ListBeanModel
   public List tlsKeyStoreCertificates;
   @ConfigDef(
      defaultValue = "SunX509",
      description = "Key manager algorithm to use with the keystore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3050,
      group = "Connection",
      label = "Keystore Key Algorithm",
      required = true,
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
)},
      type = Type.STRING
   )
   public String tlsKeyStoreAlgorithm;
   @ConfigDef(
      defaultValue = "Local",
      description = "Whether load truststore from local file or from provided certificates list.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3060,
      group = "Connection",
      label = "Truststore Location",
      required = true,
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
)},
      type = Type.MODEL
   )
   @ValueChooserModel(TrustStoreLocationValuesChooser.class)
   public TrustStoreLocationValues tlsTrustStoreLocation;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsTrustStoreLocation",
   triggeredByValues = {"Local"}
)},
      description = "Truststore file path.  Either absolute or relative to Data Collector resources folder.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3070,
      group = "Connection",
      label = "Truststore File",
      required = true,
      type = Type.STRING
   )
   public String tlsTrustStoreFile;
   @ConfigDef(
      defaultValue = "JKS",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsTrustStoreLocation",
   triggeredByValues = {"Local"}
)},
      description = "Type of certificate/key scheme to use for the truststore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3080,
      group = "Connection",
      label = "Truststore Type",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(TrustStoreTypeValuesChooser.class)
   public TrustStoreTypeValues tlsTrustStoreType;
   @ConfigDef(
      defaultValue = "",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsTrustStoreLocation",
   triggeredByValues = {"Local"}
)},
      description = "Truststore file password.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3090,
      group = "Connection",
      label = "Truststore Password",
      required = false,
      type = Type.CREDENTIAL
   )
   public CredentialValue tlsTrustStorePassword;
   @ConfigDef(
      defaultValue = "[]",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsTrustStoreLocation",
   triggeredByValues = {"Remote"}
)},
      description = "Trusted certificate used in the truststore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3070,
      group = "Connection",
      label = "Trusted Certificates",
      required = true,
      type = Type.MODEL
   )
   @ListBeanModel
   public List tlsTrustStoreCertificates;
   @ConfigDef(
      defaultValue = "SunX509",
      description = "Key manager algorithm to use with the truststore.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3100,
      group = "Connection",
      label = "Truststore Key Algorithm",
      required = true,
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
)},
      type = Type.STRING
   )
   public String tlsTrustStoreAlgorithm;
   @ConfigDef(
      defaultValue = "true",
      description = "Use only modern default secure protocol versions.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3110,
      group = "Connection",
      label = "Default Protocol Versions",
      required = true,
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
)},
      type = Type.BOOLEAN
   )
   public boolean tlsDefaultSecureProtocolVersions;
   @ConfigDef(
      defaultValue = "[]",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsDefaultSecureProtocolVersions",
   triggeredByValues = {"false"}
)},
      description = "Transport protocol versions to enable for secure connections.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3120,
      group = "Connection",
      label = "Secure Protocol Versions",
      required = true,
      triggeredByValue = {"true"},
      type = Type.MODEL
   )
   @ListBeanModel
   public List tlsSecureProtocolVersions;
   @ConfigDef(
      defaultValue = "true",
      description = "Use only modern default cipher suites.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3130,
      group = "Connection",
      label = "Default Cipher Suites",
      required = true,
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
)},
      type = Type.BOOLEAN
   )
   public boolean tlsDefaultSecureCipherSuites;
   @ConfigDef(
      defaultValue = "[]",
      dependencies = {@Dependency(
   configName = "keyStoreManagement",
   triggeredByValues = {"MANUAL"}
), @Dependency(
   configName = "tlsDefaultSecureCipherSuites",
   triggeredByValues = {"false"}
)},
      description = "Cipher suites to enable for secure connections.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 3140,
      group = "Connection",
      label = "Secure Cipher Suites",
      required = true,
      triggeredByValue = {"true"},
      type = Type.MODEL
   )
   @ListBeanModel
   public List tlsSecureCipherSuites;
   @ConfigDef(
      defaultValue = "false",
      description = "Use a proxy server to access the requested resource.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 4000,
      group = "Connection",
      label = "Use Proxy Server",
      required = true,
      type = Type.BOOLEAN
   )
   public boolean proxyEnabled;
   @ConfigDef(
      defaultValue = "https://",
      dependsOn = "proxyEnabled",
      description = "Proxy server endpoint.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 4010,
      group = "Connection",
      label = "Proxy Server",
      required = true,
      triggeredByValue = {"true"},
      type = Type.STRING
   )
   public String proxyServer;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "proxyEnabled",
      description = "User to access the proxy server.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 4020,
      group = "Connection",
      label = "Proxy User",
      required = false,
      triggeredByValue = {"true"},
      type = Type.CREDENTIAL
   )
   public CredentialValue proxyUser;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "proxyEnabled",
      description = "Password to access the proxy server.",
      displayMode = DisplayMode.ADVANCED,
      displayPosition = 4030,
      group = "Connection",
      label = "Proxy Password",
      required = false,
      triggeredByValue = {"true"},
      type = Type.CREDENTIAL
   )
   public CredentialValue proxyPassword;

   public WebClientConnectionConfigurationBean() {
      this.user = ConfigurationDefaults.user_VALUE;
      this.password = ConfigurationDefaults.password_VALUE;
      this.bearerToken = ConfigurationDefaults.bearerToken_VALUE;
      this.consumerKey = ConfigurationDefaults.consumerKey_VALUE;
      this.consumerSecret = ConfigurationDefaults.consumerSecret_VALUE;
      this.accessToken = ConfigurationDefaults.accessToken_VALUE;
      this.accessSecret = ConfigurationDefaults.accessSecret_VALUE;
      this.clientId = ConfigurationDefaults.clientId_VALUE;
      this.clientSecret = ConfigurationDefaults.clientSecret_VALUE;
      this.signingKey = ConfigurationDefaults.signingKey_VALUE;
      this.ownerUser = ConfigurationDefaults.ownerUser_VALUE;
      this.ownerPassword = ConfigurationDefaults.ownerPassword_VALUE;
      this.ownerClientId = ConfigurationDefaults.ownerClientId_VALUE;
      this.ownerClientSecret = ConfigurationDefaults.ownerClientSecret_VALUE;
      this.tlsKeyStorePassword = ConfigurationDefaults.tlsKeyStorePassword_VALUE;
      this.tlsKeyStorePrivateKey = ConfigurationDefaults.tlsKeyStorePrivateKey_VALUE;
      this.tlsTrustStorePassword = ConfigurationDefaults.tlsTrustStorePassword_VALUE;
      this.tlsDefaultSecureCipherSuites = true;
      this.proxyUser = ConfigurationDefaults.proxyUser_VALUE;
      this.proxyPassword = ConfigurationDefaults.proxyPassword_VALUE;
   }

   public DataInterchangePatternValues dataInterchangePattern() {
      return this.dataInterchangePattern;
   }

   public AuthenticationSchemeValues authenticationScheme() {
      return this.authenticationScheme;
   }

   public CredentialValue user() {
      return this.user;
   }

   public CredentialValue password() {
      return this.password;
   }

   public CredentialValue bearerToken() {
      return this.bearerToken;
   }

   public CredentialValue consumerKey() {
      return this.consumerKey;
   }

   public CredentialValue consumerSecret() {
      return this.consumerSecret;
   }

   public CredentialValue accessToken() {
      return this.accessToken;
   }

   public CredentialValue accessSecret() {
      return this.accessSecret;
   }

   public OAuth2GrantTypeValues grantType() {
      return this.grantType;
   }

   public String tokenEndpoint() {
      return this.tokenEndpoint;
   }

   public CredentialValue clientId() {
      return this.clientId;
   }

   public CredentialValue clientSecret() {
      return this.clientSecret;
   }

   public SigningAlgorithmValues signingAlgorithm() {
      return this.signingAlgorithm;
   }

   public CredentialValue signingKey() {
      return this.signingKey;
   }

   public String tokenHeaders() {
      return this.tokenHeaders;
   }

   public String tokenClaims() {
      return this.tokenClaims;
   }

   public CredentialValue ownerUser() {
      return this.ownerUser;
   }

   public CredentialValue ownerPassword() {
      return this.ownerPassword;
   }

   public CredentialValue ownerClientId() {
      return this.ownerClientId;
   }

   public CredentialValue ownerClientSecret() {
      return this.ownerClientSecret;
   }

   public List additionalParameters() {
      return this.additionalParameters;
   }

   public KeyStoreManagement keyStoreManagement() {
      return this.keyStoreManagement;
   }

   public KeyStoreLocationValues tlsKeyStoreLocation() {
      return this.tlsKeyStoreLocation;
   }

   public String tlsKeyStoreFile() {
      return this.tlsKeyStoreFile;
   }

   public KeyStoreTypeValues tlsKeyStoreType() {
      return this.tlsKeyStoreType;
   }

   public CredentialValue tlsKeyStorePassword() {
      return this.tlsKeyStorePassword;
   }

   public CredentialValue tlsKeyStorePrivateKey() {
      return this.tlsKeyStorePrivateKey;
   }

   public List tlsKeyStoreCertificates() {
      return this.tlsKeyStoreCertificates;
   }

   public String tlsKeyStoreAlgorithm() {
      return this.tlsKeyStoreAlgorithm;
   }

   public TrustStoreLocationValues tlsTrustStoreLocation() {
      return this.tlsTrustStoreLocation;
   }

   public String tlsTrustStoreFile() {
      return this.tlsTrustStoreFile;
   }

   public TrustStoreTypeValues tlsTrustStoreType() {
      return this.tlsTrustStoreType;
   }

   public CredentialValue tlsTrustStorePassword() {
      return this.tlsKeyStorePassword;
   }

   public List tlsTrustStoreCertificates() {
      return this.tlsTrustStoreCertificates;
   }

   public String tlsTrustStoreAlgorithm() {
      return this.tlsKeyStoreAlgorithm;
   }

   public boolean tlsDefaultSecureProtocolVersions() {
      return this.tlsDefaultSecureProtocolVersions;
   }

   public List tlsSecureProtocolVersions() {
      return this.tlsSecureProtocolVersions;
   }

   public boolean tlsDefaultSecureCipherSuites() {
      return this.tlsDefaultSecureCipherSuites;
   }

   public List tlsSecureCipherSuites() {
      return this.tlsSecureCipherSuites;
   }

   public boolean proxyEnabled() {
      return this.proxyEnabled;
   }

   public String proxyServer() {
      return this.proxyServer;
   }

   public CredentialValue proxyUser() {
      return this.proxyUser;
   }

   public CredentialValue proxyPassword() {
      return this.proxyPassword;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      AtomicInteger index = new AtomicInteger();
      index.set(0);
      this.additionalParameters.forEach((additionalParameter) -> {
         additionalParameter.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      index.set(0);
      this.tlsKeyStoreCertificates.forEach((tlsKeyStoreCertificate) -> {
         tlsKeyStoreCertificate.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      index.set(0);
      this.tlsTrustStoreCertificates.forEach((tlsTrustStoreCertificate) -> {
         tlsTrustStoreCertificate.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      index.set(0);
      this.tlsSecureProtocolVersions.forEach((tlsSecureProtocolVersion) -> {
         tlsSecureProtocolVersion.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      index.set(0);
      this.tlsSecureCipherSuites.forEach((tlsSecureCipherSuite) -> {
         tlsSecureCipherSuite.init(context, configuration, issues, index.get());
         index.incrementAndGet();
      });
      return issues;
   }
}
