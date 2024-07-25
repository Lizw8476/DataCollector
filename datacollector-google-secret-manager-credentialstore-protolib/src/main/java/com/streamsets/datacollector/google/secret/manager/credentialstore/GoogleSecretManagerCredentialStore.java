package com.streamsets.datacollector.google.secret.manager.credentialstore;

import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.common.base.Strings;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@CredentialStoreDef(
   label = "Google Secret Manager"
)
public class GoogleSecretManagerCredentialStore implements CredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(GoogleSecretManagerCredentialStore.class);
   static final String PROJECT_ID_PROP = "project.id";
   static final String DELIMITER_PROP = "delimiter";
   static final String DELIMITER_PROP_DEFAULT = "/";
   static final String CACHE_EXPIRATION_PROP = "cache.inactivityExpiration.millis";
   static final long CACHE_EXPIRATION_DEFAULT;
   private static final String LATEST_VERSION = "latest";
   static final String CREDENTIALS_MODE_PROP = "credentialsMode";
   static final String CREDENTIALS_MODE_DEFAULT = "default";
   static final String CREDENTIALS_MODE_JSON = "json";
   static final String CREDENTIALS_MODE_JSON_PATH = "jsonPath";
   static final String CREDENTIALS_JSON_PROP = "credentialsJson";
   static final String CREDENTIALS_JSON_FILE_PATH_PROP = "credentialsJsonFilePath";
   static final String CREDENTIALS_JSON_PATH_PROP = "credentialsJsonPath";
   private LoadingCache cache;
   private CredentialStore.Context context;
   private String delimiter;
   private CredentialsProvider credentialsProvider;

   public List init(final CredentialStore.Context context) {
      this.context = context;
      List issues = new ArrayList();
      Configuration configuration = new Configuration(context);
      long expirationMillis = configuration.get("cache.inactivityExpiration.millis", CACHE_EXPIRATION_DEFAULT);
      this.delimiter = configuration.get("delimiter", "/");
      final String projectId = configuration.get("project.id", "");
      if (Strings.isNullOrEmpty(this.delimiter)) {
         issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_00, new Object[0]));
      }

      if (Strings.isNullOrEmpty(projectId)) {
         issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_02, new Object[0]));
      }

      this.resolveCredentials(context, issues, configuration);
      if (this.credentialsProvider != null) {
         this.cache = CacheBuilder.newBuilder().expireAfterAccess(expirationMillis, TimeUnit.MILLISECONDS).build(new CacheLoader() {
            public GoogleSecretManagerCredentialValue load(@NotNull String secretId) throws Exception {
               return new GoogleSecretManagerCredentialValue(context, GoogleSecretManagerCredentialStore.this.delimiter, projectId, secretId, GoogleSecretManagerCredentialStore.this.credentialsProvider);
            }
         });
      }

      return issues;
   }

   private void resolveCredentials(CredentialStore.Context context, List issues, Configuration configuration) {
      switch (configuration.get("credentialsMode", "default")) {
         case "json":
            String credentialsJson = configuration.get("credentialsJson", null);
            if (credentialsJson != null && !credentialsJson.isEmpty()) {
               try {
                  this.credentialsProvider = FixedCredentialsProvider.create(GoogleCredentials.fromStream(new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8))));
               } catch (Exception var12) {
                  LOG.error("Unable to create Google credentials from configuration credentialsJson", var12);
                  issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_06, new Object[]{var12.getMessage()}));
               }
            } else {
               issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_05, new Object[0]));
            }
            break;
         case "jsonPath":
            String credentialsJsonFilePath = configuration.get("credentialsJsonFilePath", configuration.get("credentialsJsonPath", null));
            if (credentialsJsonFilePath != null && !credentialsJsonFilePath.isEmpty()) {
               try {
                  if (!(new File(credentialsJsonFilePath)).exists()) {
                     issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_08, new Object[]{credentialsJsonFilePath}));
                  } else {
                     this.credentialsProvider = FixedCredentialsProvider.create(GoogleCredentials.fromStream(Files.newInputStream(Paths.get(credentialsJsonFilePath))));
                  }
               } catch (Exception var11) {
                  LOG.error("Unable to create Google credentials from configuration credentialsJsonFilePath", var11);
                  issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_09, new Object[]{var11.getMessage()}));
               }
            } else {
               issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_07, new Object[0]));
            }
            break;
         case "default":
            try {
               this.credentialsProvider = FixedCredentialsProvider.create(GoogleCredentials.getApplicationDefault());
            } catch (Exception var10) {
               LOG.error("Unable to create default Google credentials", var10);
               issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_01, new Object[0]));
            }
            break;
         default:
            issues.add(context.createConfigIssue(Errors.GOOGLE_SECRET_MANAGER_04, new Object[]{credentialsMode}));
      }

   }

   public CredentialValue get(String group, String secretIdAndVersion, String options) throws StageException {
      Utils.checkNotNull(group, "group cannot be NULL");
      Utils.checkNotNull(secretIdAndVersion, "secretIdAndVersion cannot be NULL");
      if (this.cache == null) {
         throw new StageException(Errors.GOOGLE_SECRET_MANAGER_01, new Object[]{this.context.getId(), secretIdAndVersion});
      } else {
         try {
            return (CredentialValue)this.cache.get(secretIdAndVersion);
         } catch (ExecutionException var5) {
            if (var5.getCause() instanceof StageException) {
               throw (StageException)var5.getCause();
            } else {
               throw new StageException(Errors.GOOGLE_SECRET_MANAGER_01, new Object[]{this.context.getId(), secretIdAndVersion, var5});
            }
         }
      }
   }

   public void destroy() {
      if (this.cache != null) {
         this.cache.cleanUp();
         this.cache = null;
      }

   }

   public String getGroupsSecretName(String name) {
      return name.split(Pattern.quote(this.delimiter))[0] + "-groups" + this.delimiter + "latest";
   }

   static {
      CACHE_EXPIRATION_DEFAULT = TimeUnit.MINUTES.toMillis(30L);
   }
}
