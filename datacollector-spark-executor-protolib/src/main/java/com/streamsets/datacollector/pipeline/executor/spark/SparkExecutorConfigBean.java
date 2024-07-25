package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.datacollector.pipeline.executor.spark.yarn.YarnConfigBean;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SparkExecutorConfigBean {
   @ConfigDefBean
   public YarnConfigBean yarnConfigBean = new YarnConfigBean();
   @ConfigDefBean
   public CredentialsConfigBean credentialsConfigBean = new CredentialsConfigBean();
   @ConfigDef(
      type = Type.STRING,
      required = false,
      label = "Custom Spark Home",
      group = "SPARK",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC
   )
   public String sparkHome = "";
   @ConfigDef(
      type = Type.STRING,
      required = false,
      label = "Custom Java Home",
      group = "SPARK",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC
   )
   public String javaHome = "";
}
