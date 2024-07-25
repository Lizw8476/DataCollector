package com.streamsets.stage.config.azure;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.conf.connection.AzureConnection;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.BaseStageConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public abstract class AzureStageConfig extends BaseStageConfig {
   private static final String CONTAINER_RELATIVE_PATH = ".azureStageConfigContext.container";
   private static final String FILE_PREFIX_RELATIVE_PATH = ".filePrefix";
   public static final String AZURE_CONNECTION = "%s@%s";
   private AzureStageConfigContext azureStageConfigContext;

   public abstract AzureConnection getConnection();

   public abstract AzureAccessor getAccessor();

   public String getAzureContainer() {
      return this.azureStageConfigContext.getContainer();
   }

   public String getAzurePrefix() {
      return this.azureStageConfigContext.getBlobPrefix();
   }

   public StageFileAccessor getStageFileAccessor(DataConfigs dataConfigs) {
      return new AzureStageFileAccessor(dataConfigs, this, this.azureStageConfigContext.getAzureAccessor());
   }

   public String[] extractContainerAndBlobPrefix(URI url) {
      String[] ret = new String[2];
      String path = url.getPath();
      int endFirstPathElement = path.indexOf(47, 1);
      if (endFirstPathElement == -1) {
         ret[0] = path.substring(1);
         ret[1] = "";
      } else {
         ret[0] = path.substring(1, endFirstPathElement);
         ret[1] = path.substring(endFirstPathElement + 1);
         if (!ret[1].endsWith("/") && ret[1].length() > 1) {
            ret[1] = ret[1] + "/";
         }
      }

      return ret;
   }

   public List init(Stage.Context context, DataLoadingConfigs dataLoadingConfigs) {
      List issues = new ArrayList();
      String container = null;
      if (context.getRunnerId() == 0) {
         AzureStageConfigContext.Builder azureStageConfigContextBuilder = AzureStageConfigContext.builder();

         try {
            if (this.getConnection().storageContainer == null) {
               URI url = new URI(dataLoadingConfigs.getStageUrl());
               if (this.getConnectionScheme().startsWith(url.getScheme())) {
                  String[] arr = this.extractContainerAndBlobPrefix(url);
                  container = arr[0];
                  String prefix = arr[1];
                  azureStageConfigContextBuilder.setContainer(container);
                  azureStageConfigContextBuilder.setPrefix(prefix);
               } else {
                  issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_04, new Object[]{"Azure", dataLoadingConfigs.getStageUrl()}));
               }
            } else {
               container = this.getConnection().storageContainer.get();
               azureStageConfigContextBuilder.setContainer(container);
               azureStageConfigContextBuilder.setPrefix(this.filePrefix);
            }
         } catch (Exception var11) {
            issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_05, new Object[]{dataLoadingConfigs.getStageUrl()}));
         }

         if (issues.isEmpty()) {
            try {
               AzureAccessor azureAccessor = this.getAccessor();
               int status = azureAccessor.getContainerPropertiesStatus(container);
               if (status != 200) {
                  issues.add(context.createConfigIssue("STAGE", this.getStageConfigPath() + ".azureStageConfigContext.container", DataLoadingErrors.DATA_LOADING_10, new Object[]{status}));
               } else {
                  azureStageConfigContextBuilder.setAzureAccessor(azureAccessor);
               }
            } catch (StageException var10) {
               issues.add(context.createConfigIssue("STAGE", null, var10.getErrorCode(), var10.getParams()));
            }
         }

         if (this.filePrefix.startsWith("/")) {
            issues.add(context.createConfigIssue("STAGE", this.getStageConfigPath() + ".filePrefix", DataLoadingErrors.DATA_LOADING_08, new Object[0]));
         }

         if (issues.isEmpty()) {
            this.azureStageConfigContext = azureStageConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(AzureStageConfigContext.class.getName(), this.azureStageConfigContext);
         }
      } else {
         this.azureStageConfigContext = (AzureStageConfigContext)context.getStageRunnerSharedMap().get(AzureStageConfigContext.class.getName());
         if (this.azureStageConfigContext == null) {
            issues.add(context.createConfigIssue("STAGE", null, DataLoadingErrors.DATA_LOADING_09, new Object[]{"Azure Stage Configuration Context"}));
         }
      }

      return issues;
   }

   public String getStageUrl() {
      return String.format(String.format(this.getConnectionScheme(), "%s@%s"), this.azureStageConfigContext.getContainer(), this.getConnection().getAccountFqdn());
   }

   protected abstract String getStageConfigPath();

   public void destroy() {
   }
}
