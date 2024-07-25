package com.streamsets.pipeline.stage.cloudstorage.destination;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.config.DataFormat;

@StageDef(
   version = 4,
   label = "Write to Google Cloud Storage",
   description = "Writes error records to Google Cloud Storage",
   upgraderDef = "upgrader/ToErrorGoogleCloudStorageDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"gcsTargetConfig.dataFormat"}
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorGoogleCloudStorageDTarget extends GoogleCloudStorageDTarget {
   protected Target createTarget() {
      this.gcsTargetConfig.dataFormat = DataFormat.SDC_JSON;
      return new GoogleCloudStorageTarget(this.gcsTargetConfig);
   }
}
