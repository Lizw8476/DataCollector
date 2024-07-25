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
   label = "Amazon Kinesis Firehose",
   type = "STREAMSETS_AWS_KINESIS_FIREHOSE",
   description = "Connects to Amazon Kinesis Firehose",
   version = 2,
   upgraderDef = "upgrader/AwsKinesisFirehoseConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR}
)
@ConfigGroups(AwsKinesisConnectionGroups.class)
public class AwsKinesisFirehoseConnection extends AwsKinesisConnection {
   public static final String TYPE = "STREAMSETS_AWS_KINESIS_FIREHOSE";
}
