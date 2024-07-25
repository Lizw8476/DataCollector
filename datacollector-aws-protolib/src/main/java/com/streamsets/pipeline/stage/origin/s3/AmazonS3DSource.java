package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.lib.event.FinishedFileEvent;
import com.streamsets.pipeline.lib.event.NewFileEvent;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;

@StageDef(
   version = 14,
   label = "Amazon S3",
   description = "Reads files from Amazon S3",
   icon = "s3.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {NewFileEvent.class, FinishedFileEvent.class, NoMoreDataEvent.class},
   upgrader = AmazonS3SourceUpgrader.class,
   upgraderDef = "upgrader/AmazonS3DSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_gfj_ssv_yq",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,EXCEL,JSON,LOG,PARQUET,PROTOBUF,SDC_JSON,TEXT,WHOLE_FILE,XML"
)}
)},
   tags = {"Amazon", "AWS", "S3"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class AmazonS3DSource extends DPushSource {
   @ConfigDefBean
   public S3ConfigBean s3ConfigBean;

   protected PushSource createPushSource() {
      return new AmazonS3SourceImpl(this.s3ConfigBean);
   }
}
