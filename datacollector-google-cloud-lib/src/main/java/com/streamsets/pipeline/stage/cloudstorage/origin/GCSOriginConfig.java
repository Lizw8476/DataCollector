package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.lib.googlecloud.CloudStorageCredentialsConfig;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;

public class GCSOriginConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bucket",
      description = "Expression that will identify bucket for each record.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.IMPLICIT,
      group = "GCS"
   )
   public String bucketTemplate;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Common Prefix",
      description = "The common Prefix",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "GCS"
   )
   public String commonPrefix;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Prefix Pattern",
      description = "An Ant-style path pattern that defines the remaining portion of prefix excluding the common prefix",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "GCS"
   )
   public String prefixPattern;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Result Queue Size",
      group = "GCS",
      displayMode = DisplayMode.ADVANCED
   )
   public int maxResultQueueSize;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT",
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Number Of Retries",
      defaultValue = "10",
      description = "Number of retries done for GCS request failing due to connection errors",
      min = 1L,
      max = 2147483647L,
      group = "GCS",
      displayPosition = 1020,
      displayMode = DisplayMode.ADVANCED
   )
   public int numberOfRetries;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Retry Interval (ms)",
      defaultValue = "${unit:toMilliseconds(10, second)}",
      description = "Time to wait before resubmitting a GCS request",
      min = 1L,
      max = 2147483647L,
      group = "GCS",
      displayPosition = 1030,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeUnitEL.class}
   )
   public int retryInterval;
   @ConfigDefBean(
      groups = {"GCS"}
   )
   public BasicConfig basicConfig;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataParserFormatConfig;
   @ConfigDefBean(
      groups = {"ERROR_HANDLING"}
   )
   public GCSOriginErrorConfig gcsOriginErrorConfig;
   @ConfigDefBean(
      groups = {"POST_PROCESSING"}
   )
   public GCSPostProcessingConfig gcsPostProcessingConfig;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public CloudStorageCredentialsConfig credentials = new CloudStorageCredentialsConfig();

   List init(Stage.Context context, List issues) {
      this.dataParserFormatConfig.init(context, this.dataFormat, Groups.GCS.name(), "gcsOriginConfig.dataParserFormatConfig", issues);
      return issues;
   }
}
