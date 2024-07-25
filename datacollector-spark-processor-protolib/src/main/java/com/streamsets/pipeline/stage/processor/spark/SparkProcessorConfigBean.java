package com.streamsets.pipeline.stage.processor.spark;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.VaultEL;
import java.util.ArrayList;
import java.util.List;

@GenerateResourceBundle
public class SparkProcessorConfigBean {
   public static final String DEFAULT_THREAD_COUNT = "4";
   public static final String DEFAULT_APP_NAME = "SDC Spark App";
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "4",
      label = "Parallelism (Standalone Mode Only)",
      description = "Number of partitions to create per batch of records. Ignored in Cluster Mode.",
      group = "SPARK",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED
   )
   public int threadCount;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "SDC Spark App",
      label = "Application Name  (Standalone Mode Only)",
      description = "Name of the Application submitted to Spark. Ignored in Cluster Mode.",
      group = "SPARK",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public String appName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Spark Transformer Class",
      description = "Class that implements SparkTransformer API.",
      group = "SPARK",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String transformerClass;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "Init Method Arguments",
      description = "Arguments to pass to the init method of the Transformer. Use to make external connections or to read configuration or pre-existing data from external systems.",
      elDefs = {VaultEL.class},
      group = "SPARK",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public List preprocessMethodArgs = new ArrayList();
}
