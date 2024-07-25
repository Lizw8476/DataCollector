package com.streamsets.pipeline.stage.lib.kinesis.common;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.lib.aws.AWSConfig;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;
import com.streamsets.pipeline.stage.lib.aws.ProxyConfig;

public abstract class AwsKinesisConnection {
   @ConfigDefBean
   public AWSConfig awsConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "US_WEST_2",
      label = "Region",
      displayPosition = -98,
      group = "#0"
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion region;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Endpoint",
      description = "",
      defaultValue = "",
      displayPosition = -95,
      displayMode = DisplayMode.BASIC,
      dependsOn = "region",
      triggeredByValue = {"OTHER"},
      group = "#0"
   )
   public String endpoint;
   @ConfigDefBean(
      groups = {"#1"}
   )
   public ProxyConfig proxyConfig;
}
