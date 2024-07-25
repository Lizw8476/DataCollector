package com.streamsets.pipeline.stage.lib.kinesis;

import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.stage.lib.kinesis.common.AwsKinesisConnection;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Amazon Kinesis Streams",
   type = "STREAMSETS_AWS_KINESIS_STREAM",
   description = "Connects to Amazon Kinesis Streams",
   version = 2,
   upgraderDef = "upgrader/AwsKinesisStreamConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(AwsKinesisConnectionGroups.class)
public class AwsKinesisStreamConnection extends AwsKinesisConnection {
   public static final String TYPE = "STREAMSETS_AWS_KINESIS_STREAM";
}
