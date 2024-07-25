package com.streamsets.stage.config.gcs;

import com.google.api.gax.core.CredentialsProvider;
import com.streamsets.datacollector.antennadoctor.engine.jexl.StageIssueJexl;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.googlecloud.CloudStorageCredentialsConfig;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.BaseStageConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GCSStageConfig extends BaseStageConfig implements GCSCredentialConfigs, GCSConnectionConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(GCSStageConfig.class);
   private static final String STAGE_CONFIG_PATH = "config.gcsStage";
   private static final String CREDENTIALS_PROVIDER_PATH = "config.gcsStage.credentials.connection.credentialsProvider";
   private static final String FILE_PREFIX_PATH = "config.gcsStage.filePrefix";
   public static final String GS_UTIL_URL_SCHEME = "gs://";
   public static final String GCS_UTIL_URL_SCHEME = "gcs://";
   private CredentialsProvider credentialsProvider;
   @ConfigDef(
      required = true,
      label = "Bucket",
      type = Type.STRING,
      description = "Bucket name or full path to the folder to stage the files to",
      displayPosition = 65,
      group = "#0"
   )
   public String bucket;
   @ConfigDefBean(
      groups = {"#0"}
   )
   public CloudStorageCredentialsConfig credentials = new CloudStorageCredentialsConfig();
   private Stage.Context context;
   private GCSStageConfigContext gcsStageConfigContext;

   public String getGCSBucket() {
      return this.bucket;
   }

   public String getGCSBlobPrefix() {
      return this.gcsStageConfigContext.getBlobPrefix();
   }

   public String getGCSProjectId() {
      return this.credentials.getProjectId();
   }

   public String getPath() {
      return this.credentials.getPath();
   }

   public String getProjectId() {
      return this.credentials.getProjectId();
   }

   public CredentialValue getCredentialsFileContent() {
      return this.credentials.getCredentialsFileContent();
   }

   public CredentialsProvider getCredentialsProvider() {
      return this.credentialsProvider;
   }

   public List init(Stage.Context context, DataLoadingConfigs dataLoadingConfigs) {
      this.context = context;
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         List stageIssues = new ArrayList();
         this.credentials.getCredentialsProvider(context, stageIssues).ifPresent((p) -> {
            this.credentialsProvider = (CredentialsProvider) p;
         });
         if (!stageIssues.isEmpty()) {
            Iterator var6 = stageIssues.iterator();

            while(var6.hasNext()) {
               Stage.ConfigIssue stageIssue = (Stage.ConfigIssue)var6.next();
               issues.add(context.createConfigIssue("STAGE", "config.gcsStage.credentials.connection.credentialsProvider", DataLoadingErrors.DATA_LOADING_17, new Object[]{stageIssue.toString()}));
            }
         }

         if (issues.isEmpty() && this.bucket == null) {
            String scheme = String.format(this.getConnectionScheme(), "");
            this.bucket = dataLoadingConfigs.getStageUrl();
            if (this.bucket != null && !this.bucket.isEmpty() && (this.bucket.startsWith("gs://") || this.bucket.startsWith("gcs://") || this.bucket.startsWith(scheme))) {
               this.bucket = this.bucket.replace(this.getConnectionScheme(), "").replace("gs://", "").replace("gcs://", "");
            } else {
               issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_04, new Object[]{"Google Cloud Storage", dataLoadingConfigs.getStageUrl()}));
            }
         }

         GCSStageConfigContext.Builder gcsStageConfigContextBuilder = GCSStageConfigContext.builder();
         if (issues.isEmpty()) {
            gcsStageConfigContextBuilder.setBucket(this.bucket);
            gcsStageConfigContextBuilder.setBlobPrefix(this.filePrefix);
            GCSAccessor gcsAccessor = GCSAccessor.builder().setCredentialConfigs(this).setConnectionConfigs(this).build();
            gcsStageConfigContextBuilder.setGCSAccessor(gcsAccessor);
         }

         if (this.filePrefix.startsWith("/")) {
            issues.add(context.createConfigIssue("STAGE", "config.gcsStage.filePrefix", DataLoadingErrors.DATA_LOADING_08, new Object[0]));
         }

         if (issues.isEmpty()) {
            this.gcsStageConfigContext = gcsStageConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(GCSStageConfigContext.class.getName(), this.gcsStageConfigContext);
         }
      } else {
         this.gcsStageConfigContext = (GCSStageConfigContext)context.getStageRunnerSharedMap().get(GCSStageConfigContext.class.getName());
         if (this.gcsStageConfigContext == null) {
            issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_09, new Object[]{"GCS Stage Configuration Context"}));
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.context.getRunnerId() == 0 && this.gcsStageConfigContext != null) {
         GCSAccessor gcsAccessor = this.gcsStageConfigContext.getGCSAccessor();
         if (gcsAccessor != null) {
            gcsAccessor.close();
         }
      }

   }

   public String getStageUrl() {
      return String.format(this.getConnectionScheme(), this.gcsStageConfigContext.getBucket());
   }

   public StageFileAccessor getStageFileAccessor(DataConfigs dataConfigs) {
      return new GCSStageFileAccessor(dataConfigs, this, this.gcsStageConfigContext.getGCSAccessor());
   }
}
