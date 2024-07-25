package com.streamsets.pipeline.stage.executor.s3.config;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.destination.s3.S3ConnectionTargetConfig;
import com.streamsets.pipeline.stage.destination.s3.S3TargetSSEConfigBean;
import java.util.List;

public class AmazonS3ExecutorConfig {
   public static final String BEAN_PREFIX = "config.";
   public static final String S3_CONFIG_PREFIX = "config.s3Config.";
   public static final String TASK_CONFIG_PREFIX = "config.taskConfig.";
   @ConfigDefBean(
      groups = {"S3", "ADVANCED"}
   )
   public S3ConnectionTargetConfig s3Config = new S3ConnectionTargetConfig();
   @ConfigDefBean(
      groups = {"SSE"}
   )
   public S3TargetSSEConfigBean sseConfig;
   @ConfigDefBean(
      groups = {"TASKS"}
   )
   public S3TaskConfig taskConfig = new S3TaskConfig();

   public List init(Stage.Context context, List issues) {
      this.s3Config.init(context, "config.s3Config.", issues, -1);
      return issues;
   }

   public void destroy() {
      this.s3Config.destroy();
   }
}
