package com.streamsets.pipeline.lib.googlecloud;

import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.Credentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.pubsub.v1.SubscriptionAdminSettings;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class GoogleCloudCredentialsConfig {
   private static final Logger LOG = LoggerFactory.getLogger(GoogleCloudCredentialsConfig.class);
   public static final String CONF_CREDENTIALS_CREDENTIALS_PROVIDER = "conf.credentials.connection.credentialsProvider";

   public abstract CredentialsProviderType getCredentialsProvider();

   public abstract String getPath();

   public abstract String getProjectId();

   public abstract CredentialValue getCredentialsFileContent();

   public Optional<CredentialsProvider> getCredentialsProvider(Stage.Context context, List issues) {
      CredentialsProvider provider = null;
      if (this.getCredentialsProvider().equals(CredentialsProviderType.DEFAULT_PROVIDER)) {
         return Optional.of(SubscriptionAdminSettings.defaultCredentialsProviderBuilder().build());
      } else {
         if (this.getCredentialsProvider().equals(CredentialsProviderType.JSON_PROVIDER) || this.getCredentialsProvider().equals(CredentialsProviderType.JSON)) {
            final Credentials credentials = this.getCredentials(context, issues);
            provider = new FixedCredentialsProvider() {
               @Nullable
               public Credentials getCredentials() {
                  return credentials;
               }
            };
         }

         return Optional.ofNullable(provider);
      }
   }

   private Credentials getCredentials(Stage.Context context, List issues) {
      Credentials credentials = null;

      try {
         InputStream in = this.getCredentialsInputStream(context, issues);

         try {
            if (in != null) {
               credentials = ServiceAccountCredentials.fromStream(in);
            }
         } catch (Throwable var8) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (in != null) {
            in.close();
         }
      } catch (IllegalArgumentException | IOException var9) {
         LOG.error(Errors.GOOGLE_02.getMessage(), var9);
         if (context == null) {
            throw new IllegalArgumentException(Utils.format(Errors.GOOGLE_02.getMessage(), new Object[]{var9}));
         }

         issues.add(context.createConfigIssue("CREDENTIALS", "conf.credentials.connection.credentialsProvider", Errors.GOOGLE_02, new Object[0]));
      }

      return credentials;
   }

   @VisibleForTesting
   InputStream getCredentialsInputStream(Stage.Context context, List issues) throws FileNotFoundException {
      if (this.getCredentialsProvider().equals(CredentialsProviderType.JSON_PROVIDER)) {
         File credentialsFile = null;
         if (Paths.get(this.getPath()).isAbsolute()) {
            credentialsFile = new File(this.getPath());
         } else {
            credentialsFile = new File(context.getResourcesDirectory(), this.getPath());
         }

         if (credentialsFile.exists() && credentialsFile.isFile()) {
            return new FileInputStream(credentialsFile);
         } else {
            LOG.error(Errors.GOOGLE_01.getMessage(), credentialsFile.getPath());
            if (context != null) {
               issues.add(context.createConfigIssue("CREDENTIALS", "conf.credentials.connection.credentialsProvider", Errors.GOOGLE_01, new Object[]{credentialsFile.getPath()}));
               return null;
            } else {
               throw new IllegalArgumentException(Utils.format(Errors.GOOGLE_01.getMessage(), new Object[]{credentialsFile.getPath()}));
            }
         }
      } else {
         return this.getCredentialsProvider().equals(CredentialsProviderType.JSON) && !this.getCredentialsFileContent().get().isEmpty() ? new ByteArrayInputStream(this.getCredentialsFileContent().get().getBytes()) : null;
      }
   }
}
