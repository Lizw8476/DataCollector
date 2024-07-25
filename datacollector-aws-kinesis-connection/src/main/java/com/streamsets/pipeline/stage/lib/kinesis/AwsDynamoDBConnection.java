package com.streamsets.pipeline.stage.lib.kinesis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.aws.AwsRegionChooserValues;

public class AwsDynamoDBConnection {
   public static final String DYNAMODB_CONNECTION_NAME = "DynamoDB";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "US_WEST_2",
      label = "DynamoDB Region",
      description = "AWS region to connect to DynamoDB. Select one of the available regions. To specify an endpoint to connect to, select 'Other'.",
      displayPosition = -85,
      group = "#0"
   )
   @ValueChooserModel(AwsRegionChooserValues.class)
   public AwsRegion region;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "DynamoDB Endpoint",
      description = "Endpoint to connect to DynamoDB when you select 'Other' for the region.",
      defaultValue = "",
      displayPosition = -80,
      displayMode = DisplayMode.BASIC,
      dependsOn = "region",
      triggeredByValue = {"OTHER"},
      group = "#0"
   )
   public String endpoint;
}
