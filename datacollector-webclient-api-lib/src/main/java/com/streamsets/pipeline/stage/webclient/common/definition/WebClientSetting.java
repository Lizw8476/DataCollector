package com.streamsets.pipeline.stage.webclient.common.definition;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WebClientSetting implements Label {
   accessSecret("%s.connection.accessSecret"),
   accessToken("%s.connection.accessToken"),
   additionalParameterName("%s.connection.additionalParameters[%d].additionalParameterName"),
   additionalParameters("%s.connection.additionalParameters"),
   additionalParameterValue("%s.connection.additionalParameters[%d].additionalParameterValue"),
   authenticationScheme("%s.connection.authenticationScheme"),
   clientId("%s.connection.clientId"),
   clientSecret("%s.connection.clientSecret"),
   consumerKey("%s.connection.consumerKey"),
   consumerSecret("%s.connection.consumerSecret"),
   dataInterchangePattern("%s.connection.dataInterchangePattern"),
   endpoint("%s.connection.endpoint"),
   grantType("%s.connection.grantType"),
   keytabFile("%s.connection.keytabFile"),
   ownerClientId("%s.connection.ownerClientId"),
   ownerClientSecret("%s.connection.ownerClientSecret"),
   ownerPassword("%s.connection.ownerPassword"),
   ownerUser("%s.connection.ownerUser"),
   password("%s.connection.password"),
   proxyEnabled("%s.connection.proxyEnabled"),
   proxyServer("%s.connection.proxyServer"),
   proxyPassword("%s.connection.proxyPassword"),
   proxyUser("%s.connection.proxyUser"),
   principalPassword("%s.connection.principalPassword"),
   principalUser("%s.connection.principalUser"),
   signingAlgorithm("%s.connection.signingAlgorithm"),
   signingKey("%s.connection.signingKey"),
   tlsDefaultSecureCipherSuites("%s.connection.tlsDefaultSecureCipherSuites"),
   tlsDefaultSecureProtocolVersions("%s.connection.tlsDefaultSecureProtocolVersions"),
   tlsEnabled("%s.connection.tlsEnabled"),
   tlsKeyStoreAlgorithm("%s.connection.tlsKeyStoreAlgorithm"),
   tlsKeyStoreCertificate("%s.connection.tlsKeyStoreCertificates[%d].tlsKeyStoreCertificate"),
   tlsKeyStoreCertificates("%s.connection.tlsKeyStoreCertificates"),
   tlsKeyStoreFile("%s.connection.tlsKeyStoreFile"),
   tlsKeyStoreLocation("%s.connection.tlsKeyStoreLocation"),
   tlsKeyStorePassword("%s.connection.tlsKeyStorePassword"),
   tlsKeyStorePrivateKey("%s.connection.tlsKeyStorePrivateKey"),
   tlsKeyStoreType("%s.connection.tlsKeyStoreType"),
   tlsSecureCipherSuite("%s.connection.tlsSecureCipherSuites[%d].tlsSecureCipherSuite"),
   tlsSecureCipherSuites("%s.connection.tlsSecureCipherSuites"),
   tlsSecureProtocolVersion("%s.connection.tlsSecureProtocolVersions[%d].tlsSecureProtocolVersion"),
   tlsSecureProtocolVersions("%s.connection.tlsSecureProtocolVersions"),
   tlsTrustStoreAlgorithm("%s.connection.tlsTrustStoreAlgorithm"),
   tlsTrustStoreCertificate("%s.connection.tlsTrustStoreCertificates[%d].tlsTrustStoreCertificate"),
   tlsTrustStoreCertificates("%s.connection.tlsTrustStoreCertificates"),
   tlsTrustStoreFile("%s.connection.tlsTrustStoreFile"),
   tlsTrustStoreLocation("%s.connection.tlsTrustStoreLocation"),
   tlsTrustStorePassword("%s.connection.tlsTrustStorePassword"),
   tlsTrustStoreType("%s.connection.tlsTrustStoreType"),
   tokenClaims("%s.connection.tokenClaims"),
   tokenEndpoint("%s.connection.tokenEndpoint"),
   tokenHeaders("%s.connection.tokenHeaders"),
   user("%s.connection.user"),
   commonHeaderName("%s.request.commonHeaders[%d].commonHeaderName"),
   commonHeaders("%s.request.commonHeaders"),
   commonHeaderValue("%s.request.commonHeaders[%d].commonHeaderValue"),
   ingestionMode("%s.request.ingestionMode"),
   method("%s.request.method"),
   securityHeaderName("%s.request.securityHeaders[%d].securityHeaderName"),
   securityHeaders("%s.request.securityHeaders"),
   securityHeaderValue("%s.request.securityHeaders[%d].securityHeaderValue"),
   requestData("%s.requestData"),
   requestData_dataFormatConfiguration("%s.responseData.dataFormatConfiguration"),
   codes("%s.response.statusActions[%d].codes"),
   types("%s.response.statusActions[%d].types"),
   statusActions("%s.response.statusActions"),
   timeoutActions("%s.response.timeoutActions"),
   responseData("%s.responseData"),
   responseData_dataFormatConfiguration("%s.responseData.dataFormatConfiguration"),
   maxBatchWaitTime("%s.output.maxBatchWaitTime");

   private final String label;

   private WebClientSetting(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public String getRootedName(WebClientSettingRoot root) {
      return String.format(this.label, root.getLabel());
   }

   public String getRootedName(WebClientSettingRoot root, int index) {
      return String.format(this.label, root.getLabel(), index);
   }

   // $FF: synthetic method
   private static WebClientSetting[] $values() {
      return new WebClientSetting[]{accessSecret, accessToken, additionalParameterName, additionalParameters, additionalParameterValue, authenticationScheme, clientId, clientSecret, consumerKey, consumerSecret, dataInterchangePattern, endpoint, grantType, keytabFile, ownerClientId, ownerClientSecret, ownerPassword, ownerUser, password, proxyEnabled, proxyServer, proxyPassword, proxyUser, principalPassword, principalUser, signingAlgorithm, signingKey, tlsDefaultSecureCipherSuites, tlsDefaultSecureProtocolVersions, tlsEnabled, tlsKeyStoreAlgorithm, tlsKeyStoreCertificate, tlsKeyStoreCertificates, tlsKeyStoreFile, tlsKeyStoreLocation, tlsKeyStorePassword, tlsKeyStorePrivateKey, tlsKeyStoreType, tlsSecureCipherSuite, tlsSecureCipherSuites, tlsSecureProtocolVersion, tlsSecureProtocolVersions, tlsTrustStoreAlgorithm, tlsTrustStoreCertificate, tlsTrustStoreCertificates, tlsTrustStoreFile, tlsTrustStoreLocation, tlsTrustStorePassword, tlsTrustStoreType, tokenClaims, tokenEndpoint, tokenHeaders, user, commonHeaderName, commonHeaders, commonHeaderValue, ingestionMode, method, securityHeaderName, securityHeaders, securityHeaderValue, requestData, requestData_dataFormatConfiguration, codes, types, statusActions, timeoutActions, responseData, responseData_dataFormatConfiguration, maxBatchWaitTime};
   }
}
