package com.streamsets.pipeline.stage.cloudstorage.executor;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.cloudstorage.executor.configuration.GoogleCloudStorageCredentialsConfig;
import com.streamsets.pipeline.stage.cloudstorage.executor.configuration.GoogleCloudStorageTaskConfig;
import java.util.List;

public class GoogleCloudStorageExecutorConfig {
   public static final String BEAN_NAME = "config";
   @ConfigDefBean(
      groups = {"TASK"}
   )
   public GoogleCloudStorageTaskConfig taskConfig = new GoogleCloudStorageTaskConfig();
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public GoogleCloudStorageCredentialsConfig credentialsConfig = new GoogleCloudStorageCredentialsConfig();

   public void init(Stage.Context context, List issues) {
   }

   public void destroy() {
   }
}
