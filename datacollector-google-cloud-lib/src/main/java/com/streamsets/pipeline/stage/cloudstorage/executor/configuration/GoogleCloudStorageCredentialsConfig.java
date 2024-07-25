package com.streamsets.pipeline.stage.cloudstorage.executor.configuration;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.googlecloud.CloudStorageCredentialsConfig;
import java.util.List;

public class GoogleCloudStorageCredentialsConfig extends CloudStorageCredentialsConfig {
   public static final String BEAN_NAME = "credentialsConfig";

   public void init(Stage.Context context, List issues) {
   }

   public void destroy() {
   }
}
