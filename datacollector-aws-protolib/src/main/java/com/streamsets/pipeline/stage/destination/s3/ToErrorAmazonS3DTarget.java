package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.SdcRecordGeneratorService;

@StageDef(
   version = 15,
   label = "Write to Amazon S3",
   description = "Writes error records to Amazon S3",
   upgraderDef = "upgrader/ToErrorAmazonS3DTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r",
   services = {@ServiceDependency(
   service = SdcRecordGeneratorService.class
)}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorAmazonS3DTarget extends AmazonS3DTarget {
   protected Target createTarget() {
      return new AmazonS3Target(this.s3TargetConfigBean, true);
   }
}
