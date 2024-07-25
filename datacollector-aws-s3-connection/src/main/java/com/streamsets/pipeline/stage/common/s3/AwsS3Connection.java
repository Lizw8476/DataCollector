package com.streamsets.pipeline.stage.common.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.Dependency;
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
   label = "Amazon S3",
   type = "STREAMSETS_AWS_S3",
   description = "Connects to Amazon S3",
   version = 3,
   upgraderDef = "upgrader/AwsS3Connection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(AwsS3ConnectionGroups.class)
public class AwsS3Connection {
   public static final String TYPE = "STREAMSETS_AWS_S3";
   @ConfigDefBean
   public AWSConfig awsConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Specific Region",
      description = "Enables choosing a specific region or endpoint, instead of the S3 default global endpoint (s3.amazonaws.com)",
      displayPosition = -98,
      group = "#0",
      defaultValue = "false"
   )
   public boolean useRegion = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "US_WEST_2",
      label = "Region",
      displayPosition = -95,
      dependsOn = "useRegion",
      triggeredByValue = {"true"},
      group = "#0"
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion region;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Endpoint",
      description = "",
      defaultValue = "",
      displayPosition = -90,
      dependencies = {@Dependency(
   configName = "useRegion",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "region",
   triggeredByValues = {"OTHER"}
)},
      group = "#0"
   )
   public String endpoint;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Custom Endpoint",
      description = "Enables choosing a specific signing region for custom endpoints",
      displayPosition = -89,
      dependencies = {@Dependency(
   configName = "useRegion",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "region",
   triggeredByValues = {"OTHER"}
)},
      group = "#0",
      defaultValue = "false"
   )
   public boolean isCustomEndpoint = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Signing region",
      description = "Region used by custom endpoints for authentication purposes",
      defaultValue = "US_WEST_2",
      displayPosition = -88,
      dependencies = {@Dependency(
   configName = "isCustomEndpoint",
   triggeredByValues = {"true"}
)},
      group = "#0"
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion signingRegion;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Custom Region",
      displayPosition = -87,
      dependencies = {@Dependency(
   configName = "isCustomEndpoint",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "signingRegion",
   triggeredByValues = {"OTHER"}
)},
      group = "#0"
   )
   public String specifiedCustomRegion;
   @ConfigDefBean(
      groups = {"#1"}
   )
   public ProxyConfig proxyConfig;
}
