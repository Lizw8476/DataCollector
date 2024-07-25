package com.streamsets.pipeline.stage.common.sqs;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.stage.lib.aws.AWSConfig;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;
import com.streamsets.pipeline.stage.lib.aws.ProxyConfig;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Amazon SQS",
   type = "STREAMSETS_AWS_SQS",
   description = "Connects to Amazon SQS",
   version = 2,
   upgraderDef = "upgrader/AwsSqsConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(AwsSqsConnectionGroups.class)
public class AwsSqsConnection {
   public static final String TYPE = "STREAMSETS_AWS_SQS";
   @ConfigDefBean
   public AWSConfig awsConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "US_WEST_2",
      label = "Region",
      displayPosition = -95,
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
      displayPosition = -90,
      dependsOn = "region",
      triggeredByValue = {"OTHER"},
      group = "SQS"
   )
   public String endpoint;
   @ConfigDefBean(
      groups = {"#1"}
   )
   public ProxyConfig proxyConfig;
}
