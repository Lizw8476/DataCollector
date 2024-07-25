package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;

@StageDef(
   version = 15,
   label = "Amazon S3",
   description = "Writes to Amazon S3",
   icon = "s3.png",
   upgrader = AmazonS3TargetUpgrader.class,
   upgraderDef = "upgrader/AmazonS3DTarget.yaml",
   producesEvents = true,
   eventDefs = {WholeFileProcessedEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_pxb_j3r_rt",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   services = {@ServiceDependency(
   service = DataFormatGeneratorService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,JSON,PARQUET,PROTOBUF,SDC_JSON,TEXT,WHOLE_FILE"
)}
)},
   tags = {"Amazon", "AWS", "S3"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class AmazonS3DTarget extends DTarget {
   @ConfigDefBean
   public S3TargetConfigBean s3TargetConfigBean;

   protected Target createTarget() {
      return new AmazonS3Target(this.s3TargetConfigBean, false);
   }
}
