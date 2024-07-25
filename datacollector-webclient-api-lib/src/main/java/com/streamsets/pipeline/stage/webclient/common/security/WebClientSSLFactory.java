package com.streamsets.pipeline.stage.webclient.common.security;

import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.security.KeyStoreBuilder;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.constant.RuntimeConstants;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientKeyStoreCertificateConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientSecureCipherSuiteConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientSecureProtocolVersionConfiguration;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreLocationValues;
import com.streamsets.pipeline.stage.webclient.common.domain.KeyStoreManagement;
import com.streamsets.pipeline.stage.webclient.common.domain.TrustStoreLocationValues;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.PKIXBuilderParameters;
import java.security.cert.X509CertSelector;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.net.ssl.CertPathTrustManagerParameters;
import javax.net.ssl.KeyManagerFactory;
import nl.altindag.ssl.SSLFactory;
import nl.altindag.ssl.trustmanager.trustoptions.TrustStoreTrustOptions;

public class WebClientSSLFactory {
   private static final Map KEYSTORE_KEY_ALGORITHM = ImmutableMap.of("SunX509", (keyStore) -> {
      return new CertPathTrustManagerParameters(new PKIXBuilderParameters(keyStore, new X509CertSelector()));
   });
   private final WebClientRealm realm;
   private final SSLFactory sslFactory;
   private final WebClientSSLContext context;

   public WebClientSSLFactory(WebClientRealm realm) {
      this.realm = realm;
      this.context = new WebClientSSLContext();
      this.sslFactory = this.create();
   }

   public Optional get() {
      return Optional.ofNullable(this.sslFactory);
   }

   private SSLFactory create() {
      SSLFactory result = null;
      WebClientConnectionConfigurationBean config = this.realm.getConfiguration().connection();
      this.context.setConfig(config);
      if (!this.context.getConfig().keyStoreManagement().equals(KeyStoreManagement.AUTOMATIC)) {
         if ((this.context.getConfig().tlsKeyStoreLocation().equals(KeyStoreLocationValues.Remote) || this.context.getConfig().tlsTrustStoreLocation().equals(TrustStoreLocationValues.Remote)) && this.context.getConfig().tlsKeyStoreCertificates().isEmpty()) {
            throw new StageException(WebClientError.WEB_CLIENT_CONFIGURATION_0012, new Object[0]);
         }

         Path trustStorePath = Path.of(this.context.getConfig().tlsTrustStoreFile());
         char[] trustStorePass = this.context.getConfig().tlsTrustStorePassword().get().toCharArray();
         String trustStoreType = this.context.getConfig().tlsTrustStoreType().getName();
         TrustStoreTrustOptions trustStoreOptions = (TrustStoreTrustOptions)Optional.ofNullable((TrustStoreTrustOptions)KEYSTORE_KEY_ALGORITHM.get(this.context.getConfig().tlsTrustStoreAlgorithm())).orElseThrow(() -> {
            return new StageException(WebClientError.WEB_CLIENT_RUNTIME_0042, new Object[]{"Trust", this.context.getConfig().tlsTrustStoreAlgorithm()});
         });
         SSLFactory.Builder builder = SSLFactory.builder().withDefaultTrustMaterial().withSystemTrustMaterial().withTrustMaterial(trustStorePath, trustStorePass, trustStoreType, trustStoreOptions);
         this.context.setBuilder(builder);
         if (this.context.getConfig().keyStoreManagement().equals(KeyStoreManagement.MANUAL)) {
            if (this.context.getConfig().tlsKeyStoreLocation().equals(KeyStoreLocationValues.Local)) {
               this.configureLocalKeyStore(this.context);
            } else {
               this.configureRemoteKeyStore(this.context);
            }
         }

         String[] cipherSuites;
         if (!this.context.getConfig().tlsDefaultSecureProtocolVersions()) {
            cipherSuites = (String[])this.context.getConfig().tlsSecureProtocolVersions().stream().map(WebClientSecureProtocolVersionConfiguration::tlsSecureProtocolVersion).toArray((x$0) -> {
               return new String[x$0];
            });
            this.context.getBuilder().withProtocols(cipherSuites);
         }

         if (!this.context.getConfig().tlsDefaultSecureCipherSuites()) {
            cipherSuites = (String[])this.context.getConfig().tlsSecureCipherSuites().stream().map(WebClientSecureCipherSuiteConfiguration::tlsSecureCipherSuite).toArray((x$0) -> {
               return new String[x$0];
            });
            this.context.getBuilder().withCiphers(cipherSuites);
         }

         result = this.context.getBuilder().build();
      }

      return result;
   }

   private void configureLocalKeyStore(WebClientSSLContext context) {
      Path keyStorePath = Path.of(context.getConfig().tlsKeyStoreFile());
      char[] keyStorePass = context.getConfig().tlsKeyStorePassword().get().toCharArray();
      String keyStoreType = context.getConfig().tlsKeyStoreType().getName();
      context.getBuilder().withIdentityMaterial(keyStorePath, keyStorePass, keyStoreType);
   }

   private void configureRemoteKeyStore(WebClientSSLContext context) {
      KeyStore keyStore = (new KeyStoreBuilder()).addCertificatePem(((WebClientKeyStoreCertificateConfiguration)context.getConfig().tlsKeyStoreCertificates().get(0)).tlsKeyStoreCertificate().get()).addPrivateKey(context.getConfig().tlsKeyStorePrivateKey().get(), "", (List)context.getConfig().tlsKeyStoreCertificates().stream().map(WebClientKeyStoreCertificateConfiguration::tlsKeyStoreCertificate).map(CredentialValue::get).collect(Collectors.toList())).build();

      KeyManagerFactory keyManagerFactory;
      try {
         keyManagerFactory = KeyManagerFactory.getInstance(context.getConfig().tlsKeyStoreAlgorithm());
      } catch (NoSuchAlgorithmException var6) {
         throw new StageException(WebClientError.WEB_CLIENT_CONFIGURATION_0013, new Object[]{var6.toString()});
      }

      try {
         keyManagerFactory.init(keyStore, RuntimeConstants.EMPTY_KEYSTORE_PASSWORD_BYTES);
      } catch (KeyStoreException | UnrecoverableKeyException | NoSuchAlgorithmException var5) {
         throw new StageException(WebClientError.WEB_CLIENT_CONFIGURATION_0014, new Object[]{var5.toString()});
      }

      context.getBuilder().withIdentityMaterial(keyManagerFactory);
   }
}
