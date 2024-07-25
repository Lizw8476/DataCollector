package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.pulsar.connection.PulsarConnection;
import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import org.apache.pulsar.client.api.AuthenticationFactory;
import org.apache.pulsar.client.api.ClientBuilder;
import org.apache.pulsar.client.api.PulsarClientException;
import org.apache.pulsar.client.impl.auth.AuthenticationTls;
import org.apache.pulsar.client.impl.auth.oauth2.AuthenticationFactoryOAuth2;

public class PulsarSecurityUtils {
   private PulsarSecurityUtils() {
      throw new IllegalStateException("Utility class");
   }

   public static void configurePulsarBuilder(Stage.Context context, PulsarConnection connection, ClientBuilder builder) throws StageException {
      if (connection.tlsEnabled) {
         String caCertFileFullPath = getAbsolutePath(context, connection.caCertPem, PulsarErrors.PULSAR_11, PulsarErrors.PULSAR_12);
         builder.tlsTrustCertsFilePath(caCertFileFullPath);
         if (connection.jwtAuthEnabled) {
            configureJwtAuth(connection, builder);
         } else if (connection.tlsAuthEnabled) {
            configureTlsAuth(context, connection, builder);
         }
      }

      if (connection.useOauth) {
         configureOauth(connection, builder);
      }

   }

   private static void configureJwtAuth(PulsarConnection connection, ClientBuilder builder) throws StageException {
      if (connection.jwtToken.get().trim().isEmpty()) {
         throw new StageException(PulsarErrors.PULSAR_26, new Object[0]);
      } else {
         builder.authentication(AuthenticationFactory.token(connection.jwtToken.get()));
      }
   }

   private static void configureTlsAuth(Stage.Context context, PulsarConnection connection, ClientBuilder builder) throws StageException {
      Map authParams = new HashMap();
      authParams.put("tlsCertFile", getAbsolutePath(context, connection.clientCertPem, PulsarErrors.PULSAR_13, PulsarErrors.PULSAR_14));
      authParams.put("tlsKeyFile", getAbsolutePath(context, connection.clientKeyPem, PulsarErrors.PULSAR_15, PulsarErrors.PULSAR_16));

      try {
         builder.authentication(AuthenticationFactory.create(AuthenticationTls.class.getName(), authParams));
      } catch (PulsarClientException.UnsupportedAuthenticationException var5) {
         throw new StageException(PulsarErrors.PULSAR_17, new Object[]{var5.toString(), var5});
      }
   }

   private static void configureOauth(PulsarConnection connection, ClientBuilder builder) throws StageException {
      URL issuerUrl;
      try {
         issuerUrl = new URL(connection.issuerUrl.get());
      } catch (MalformedURLException var6) {
         throw new StageException(PulsarErrors.PULSAR_27, new Object[]{var6.getMessage()});
      }

      URL credentialsUrl;
      try {
         credentialsUrl = new URL(connection.credentialsUrl);
      } catch (MalformedURLException var5) {
         throw new StageException(PulsarErrors.PULSAR_28, new Object[]{var5.getMessage()});
      }

      builder.authentication(AuthenticationFactoryOAuth2.clientCredentials(issuerUrl, credentialsUrl, connection.audience.get()));
   }

   private static String getAbsolutePath(Stage.Context context, String resourcePath, PulsarErrors errorVoid, PulsarErrors errorNotExists) {
      if (resourcePath != null && !resourcePath.trim().isEmpty()) {
         String absolutePath = getAbsolutePath(context, resourcePath.trim());
         if (!checkFileExists(absolutePath)) {
            throw new StageException(errorNotExists, new Object[0]);
         } else {
            return absolutePath;
         }
      } else {
         throw new StageException(errorVoid, new Object[0]);
      }
   }

   private static String getAbsolutePath(Stage.Context context, String resourcePath) {
      return Paths.get(context.getResourcesDirectory(), resourcePath).toString();
   }

   private static boolean checkFileExists(String fileAbsolutePath) {
      File file = new File(fileAbsolutePath);
      return file.exists();
   }
}
