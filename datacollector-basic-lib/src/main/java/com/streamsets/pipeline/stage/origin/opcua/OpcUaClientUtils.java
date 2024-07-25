package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.StageException;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.UnrecoverableKeyException;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Optional;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfig;
import org.eclipse.milo.opcua.sdk.client.api.config.OpcUaClientConfigBuilder;
import org.eclipse.milo.opcua.sdk.client.api.identity.AnonymousProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.IdentityProvider;
import org.eclipse.milo.opcua.sdk.client.api.identity.UsernameProvider;
import org.eclipse.milo.opcua.stack.core.UaException;
import org.eclipse.milo.opcua.stack.core.channel.EncodingLimits;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
import org.eclipse.milo.opcua.stack.core.types.structured.EndpointDescription;

public class OpcUaClientUtils {
   private OpcUaClientUtils() {
   }

   static OpcUaClient createClient(OpcUaClientSourceConfigBean conf) throws UaException {
      return OpcUaClient.create(conf.connection.resourceUrl.get(), (endpoints) -> {
         return getEndpoint(endpoints, conf);
      }, (clientConfigBuilder) -> {
         return buildConfig(clientConfigBuilder, conf);
      });
   }

   static Optional getEndpoint(List<EndpointDescription> endpoints, OpcUaClientSourceConfigBean conf) {
      SecurityPolicy securityPolicy = conf.connection.securityPolicy.getSecurityPolicy();
      EndpointDescription endpoint = (EndpointDescription)endpoints.stream().filter((e) -> {
         return securityPolicy.getUri().equals(e.getSecurityPolicyUri());
      }).findFirst().orElseThrow(() -> {
         return new StageException(Errors.OPC_UA_01, new Object[0]);
      });
      if (conf.connection.overrideHost) {
         endpoint = new EndpointDescription(conf.connection.resourceUrl.get(), endpoint.getServer(), endpoint.getServerCertificate(), endpoint.getSecurityMode(), endpoint.getSecurityPolicyUri(), endpoint.getUserIdentityTokens(), endpoint.getTransportProfileUri(), endpoint.getSecurityLevel());
      }

      return Optional.ofNullable(endpoint);
   }

   static OpcUaClientConfig buildConfig(OpcUaClientConfigBuilder clientConfigBuilder, OpcUaClientSourceConfigBean conf) {
      EncodingLimits encodingLimits = new EncodingLimits(conf.encodingLimitsConf.maxChunkSize, conf.encodingLimitsConf.maxChunkCount, conf.encodingLimitsConf.maxMessageSize, conf.encodingLimitsConf.maxRecursionDepth);
      clientConfigBuilder.setApplicationName(LocalizedText.english(conf.applicationName)).setApplicationUri(conf.connection.tlsConfig.isEnabled() ? conf.connection.applicationUri.get() : conf.applicationUri).setRequestTimeout(Unsigned.uint(conf.requestTimeoutMillis)).setSessionTimeout(Unsigned.uint(conf.sessionTimeoutMillis)).setEncodingLimits(encodingLimits);
      SecurityPolicy securityPolicy = conf.connection.securityPolicy.getSecurityPolicy();
      if (!securityPolicy.equals(SecurityPolicy.None)) {
         KeyStore keyStore = conf.connection.tlsConfig.getKeyStore();
         if (keyStore != null) {
            try {
               Key clientPrivateKey = keyStore.getKey(conf.connection.clientKeyAlias, conf.connection.tlsConfig.keyStorePassword.get().toCharArray());
               if (clientPrivateKey instanceof PrivateKey) {
                  X509Certificate clientCertificate = (X509Certificate)keyStore.getCertificate(conf.connection.clientKeyAlias);
                  PublicKey clientPublicKey = clientCertificate.getPublicKey();
                  KeyPair clientKeyPair = new KeyPair(clientPublicKey, (PrivateKey)clientPrivateKey);
                  clientConfigBuilder.setCertificate(clientCertificate).setKeyPair(clientKeyPair);
               }
            } catch (NoSuchAlgorithmException | UnrecoverableKeyException | KeyStoreException var9) {
               throw new StageException(Errors.OPC_UA_13, new Object[]{conf.connection.clientKeyAlias});
            }
         }
      }

      IdentityProvider identityProvider = new AnonymousProvider();
      if (conf.connection.useUsernameAndPassword) {
         identityProvider = new UsernameProvider(conf.connection.username.get(), conf.connection.password.get());
      }

      clientConfigBuilder.setIdentityProvider((IdentityProvider)identityProvider);
      return clientConfigBuilder.build();
   }
}
