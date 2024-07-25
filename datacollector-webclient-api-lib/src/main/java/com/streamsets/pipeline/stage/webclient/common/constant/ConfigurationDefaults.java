package com.streamsets.pipeline.stage.webclient.common.constant;

import com.streamsets.pipeline.api.credential.CredentialValue;

public abstract class ConfigurationDefaults {
   public static final String dataInterchangePattern_DEFAULT = "OneStep";
   public static final String requestEndpoint_DEFAULT = "https://";
   public static final String responseEndpoint_DEFAULT = "https://";
   public static final String authentication_DEFAULT = "None";
   public static final String user_DEFAULT = "";
   public static final CredentialValue user_VALUE = () -> {
      return "";
   };
   public static final String password_DEFAULT = "";
   public static final CredentialValue password_VALUE = () -> {
      return "";
   };
   public static final String bearerToken_DEFAULT = "";
   public static final CredentialValue bearerToken_VALUE = () -> {
      return "";
   };
   public static final String consumerKey_DEFAULT = "";
   public static final CredentialValue consumerKey_VALUE = () -> {
      return "";
   };
   public static final String consumerSecret_DEFAULT = "";
   public static final CredentialValue consumerSecret_VALUE = () -> {
      return "";
   };
   public static final String accessToken_DEFAULT = "";
   public static final CredentialValue accessToken_VALUE = () -> {
      return "";
   };
   public static final String accessSecret_DEFAULT = "";
   public static final CredentialValue accessSecret_VALUE = () -> {
      return "";
   };
   public static final String grantType_DEFAULT = "ClientCredentials";
   public static final String tokenEndpoint_DEFAULT = "https://";
   public static final String clientId_DEFAULT = "";
   public static final CredentialValue clientId_VALUE = () -> {
      return "";
   };
   public static final String clientSecret_DEFAULT = "";
   public static final CredentialValue clientSecret_VALUE = () -> {
      return "";
   };
   public static final String signingAlgorithm_DEFAULT = "NONE";
   public static final String signingKey_DEFAULT = "";
   public static final CredentialValue signingKey_VALUE = () -> {
      return "";
   };
   public static final String tokenHeaders_DEFAULT = "";
   public static final String tokenClaims_DEFAULT = "";
   public static final String ownerUser_DEFAULT = "";
   public static final CredentialValue ownerUser_VALUE = () -> {
      return "";
   };
   public static final String ownerPassword_DEFAULT = "";
   public static final CredentialValue ownerPassword_VALUE = () -> {
      return "";
   };
   public static final String ownerClientId_DEFAULT = "";
   public static final CredentialValue ownerClientId_VALUE = () -> {
      return "";
   };
   public static final String ownerClientSecret_DEFAULT = "";
   public static final CredentialValue ownerClientSecret_VALUE = () -> {
      return "";
   };
   public static final String additionalParameters_DEFAULT = "[]";
   public static final String additionalParameterName_DEFAULT = "";
   public static final String additionalParameterValue_DEFAULT = "";
   public static final CredentialValue additionalParameterValue_VALUE = () -> {
      return "";
   };
   public static final String principalUser_DEFAULT = "";
   public static final CredentialValue principalUser_VALUE = () -> {
      return "";
   };
   public static final String principalPassword_DEFAULT = "";
   public static final CredentialValue principalPassword_VALUE = () -> {
      return "";
   };
   public static final String keytabFile_DEFAULT = "";
   public static final String keyStoreManagement_DEFAULT = "AUTOMATIC";
   public static final String tlsKeyStoreLocation_DEFAULT = "Local";
   public static final String tlsKeyStoreFile_DEFAULT = "";
   public static final String tlsKeyStoreType_DEFAULT = "JKS";
   public static final String tlsKeyStorePassword_DEFAULT = "";
   public static final CredentialValue tlsKeyStorePassword_VALUE = () -> {
      return "";
   };
   public static final String tlsKeyStorePrivateKey_DEFAULT = "";
   public static final CredentialValue tlsKeyStorePrivateKey_VALUE = () -> {
      return "";
   };
   public static final String tlsKeyStoreCertificates_DEFAULT = "[]";
   public static final String tlsKeyStoreCertificate_DEFAULT = "";
   public static final CredentialValue tlsKeyStoreCertificate_VALUE = () -> {
      return "";
   };
   public static final String tlsKeyStoreAlgorithm_DEFAULT = "SunX509";
   public static final String tlsTrustStoreLocation_DEFAULT = "Local";
   public static final String tlsTrustStoreFile_DEFAULT = "";
   public static final String tlsTrustStoreType_DEFAULT = "JKS";
   public static final String tlsTrustStorePassword_DEFAULT = "";
   public static final CredentialValue tlsTrustStorePassword_VALUE = () -> {
      return "";
   };
   public static final String tlsTrustStoreCertificates_DEFAULT = "[]";
   public static final String tlsTrustStoreCertificate_DEFAULT = "";
   public static final CredentialValue tlsTrustStoreCertificate_VALUE = () -> {
      return "";
   };
   public static final String tlsTrustStoreAlgorithm_DEFAULT = "SunX509";
   public static final String tlsDefaultSecureProtocolVersions_DEFAULT = "true";
   public static final String tlsSecureProtocolVersions_DEFAULT = "[]";
   public static final String tlsDefaultSecureCipherSuites_DEFAULT = "true";
   public static final String tlsSecureProtocolVersion_DEFAULT = "";
   public static final String tlsSecureCipherSuites_DEFAULT = "[]";
   public static final String tlsSecureCipherSuite_DEFAULT = "";
   public static final String proxyEnabled_DEFAULT = "false";
   public static final String proxyServer_DEFAULT = "https://";
   public static final String proxyUser_DEFAULT = "";
   public static final CredentialValue proxyUser_VALUE = () -> {
      return "";
   };
   public static final String proxyPassword_DEFAULT = "";
   public static final CredentialValue proxyPassword_VALUE = () -> {
      return "";
   };
   public static final String groupingStyle_DEFAULT = "Record";
   public static final String method_DEFAULT = "Get";
   public static final String methodExpression_DEFAULT = "";
   public static final String ingestionMode_DEFAULT = "Polling";
   public static final String pollingInterval_DEFAULT = "${unit:convert(5, second, millisecond)}";
   public static final String commonHeaders_DEFAULT = "[]";
   public static final String securityHeaders_DEFAULT = "[]";
   public static final String commonHeaderName_DEFAULT = "";
   public static final String commonHeaderValue_DEFAULT = "";
   public static final String securityHeaderName_DEFAULT = "";
   public static final String securityHeaderValue_DEFAULT = "";
   public static final CredentialValue securityHeaderValue_VALUE = () -> {
      return "";
   };
   public static final String body_DEFAULT = "";
   public static final String defaultRequestContentType_DEFAULT = "application/json";
   public static final String requestTimeZone_DEFAULT = "UTC";
   public static final String requestWaitTime_DEFAULT = "${unit:milliseconds(1)}";
   public static final String requestThreads_DEFAULT = "-2";
   public static final int requestThreads_ONE = 1;
   public static final String request_dataFormat_DEFAULT = "JSON";
   public static final String informationalHandling_DEFAULT = "true";
   public static final String successfulHandling_DEFAULT = "true";
   public static final String redirectionHandling_DEFAULT = "true";
   public static final String paginationMode_DEFAULT = "None";
   public static final String nextPageLinkBase_DEFAULT = "";
   public static final String nextPageLinkPath_DEFAULT = "";
   public static final String startAt_DEFAULT = "1";
   public static final String stopAt_DEFAULT = "-1";
   public static final String stopCondition_DEFAULT = "${false}";
   public static final String resultFieldPath_DEFAULT = "";
   public static final String keepAllFields_DEFAULT = "false";
   public static final String statusAction_status_DEFAULT = "[\"Default\"]";
   public static final String statusAction_action_DEFAULT = "ConstantRetry";
   public static final String statusAction_backoff_DEFAULT = "${unit:toMilliseconds(1, second)}";
   public static final String statusAction_retries_DEFAULT = "5";
   public static final String statusAction_failure_DEFAULT = "Error";
   public static final String timeoutAction_type_DEFAULT = "[\"Default\"]";
   public static final String timeoutAction_timeout_DEFAULT = "${unit:toMilliseconds(5, second)}";
   public static final String timeoutAction_action_DEFAULT = "ConstantRetry";
   public static final String timeoutAction_backoff_DEFAULT = "${unit:toMilliseconds(1, second)}";
   public static final String timeoutAction_retries_DEFAULT = "5";
   public static final String timeoutAction_failure_DEFAULT = "Error";
   public static final String errorField_DEFAULT = "outErrorBody";
   public static final String collectMode_DEFAULT = "String";
   public static final String response_dataFormat_DEFAULT = "JSON";
   public static final String maxBatchSize_DEFAULT = "20000";
   public static final String maxWaitTime_DEFAULT = "${unit:toMilliseconds(30, second)}";
   public static final String multipleValuesBehavior_DEFAULT = "FIRST_ONLY";
   public static final String missingValuesBehavior_DEFAULT = "PASS_RECORD_ON";
}
