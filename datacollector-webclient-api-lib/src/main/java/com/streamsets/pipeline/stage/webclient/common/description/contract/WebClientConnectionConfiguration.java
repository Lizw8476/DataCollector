package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.webclient.common.domain.AuthenticationSchemeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.DataInterchangePatternValues;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreLocationValues;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreManagement;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreTypeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.OAuth2GrantTypeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.SigningAlgorithmValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreLocationValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreTypeValues;
import java.util.List;

public interface WebClientConnectionConfiguration {
   DataInterchangePatternValues dataInterchangePattern();

   String requestEndpoint();

   String responseEndpoint();

   AuthenticationSchemeValues authenticationScheme();

   CredentialValue user();

   CredentialValue bearerToken();

   CredentialValue password();

   CredentialValue consumerKey();

   CredentialValue consumerSecret();

   CredentialValue accessToken();

   CredentialValue accessSecret();

   OAuth2GrantTypeValues grantType();

   String tokenEndpoint();

   CredentialValue clientId();

   CredentialValue clientSecret();

   SigningAlgorithmValues signingAlgorithm();

   CredentialValue signingKey();

   String tokenHeaders();

   String tokenClaims();

   CredentialValue ownerUser();

   CredentialValue ownerPassword();

   CredentialValue ownerClientId();

   CredentialValue ownerClientSecret();

   List additionalParameters();

   KeyStoreManagement keyStoreManagement();

   KeyStoreLocationValues tlsKeyStoreLocation();

   String tlsKeyStoreFile();

   KeyStoreTypeValues tlsKeyStoreType();

   CredentialValue tlsKeyStorePassword();

   CredentialValue tlsKeyStorePrivateKey();

   List tlsKeyStoreCertificates();

   String tlsKeyStoreAlgorithm();

   TrustStoreLocationValues tlsTrustStoreLocation();

   String tlsTrustStoreFile();

   TrustStoreTypeValues tlsTrustStoreType();

   CredentialValue tlsTrustStorePassword();

   List tlsTrustStoreCertificates();

   String tlsTrustStoreAlgorithm();

   boolean tlsDefaultSecureProtocolVersions();

   List tlsSecureProtocolVersions();

   boolean tlsDefaultSecureCipherSuites();

   List tlsSecureCipherSuites();

   boolean proxyEnabled();

   String proxyServer();

   CredentialValue proxyUser();

   CredentialValue proxyPassword();
}
