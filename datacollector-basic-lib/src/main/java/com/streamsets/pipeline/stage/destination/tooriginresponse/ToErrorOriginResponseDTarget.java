package com.streamsets.pipeline.stage.destination.tooriginresponse;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import java.util.HashMap;
import java.util.Map;

@StageDef(
   version = 2,
   label = "Send Response to Origin",
   description = "Sends error records and the specified status code to a response-enabled origin",
   icon = "response.png",
   upgraderDef = "upgrader/ToErrorOriginResponseDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_mzv_rgp_q2b"
)
@ErrorStage
@HideStage({Type.ERROR_STAGE})
@GenerateResourceBundle
public class ToErrorOriginResponseDTarget extends DTarget {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.NUMBER,
      label = "Status Code",
      defaultValue = "500",
      description = "Response Status Code",
      displayPosition = 10
   )
   public int statusCode = 500;
   @ConfigDef(
      required = false,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MAP,
      label = "Response Headers",
      description = "Headers to include in the response",
      displayPosition = 20
   )
   public Map headers = new HashMap();

   protected Target createTarget() {
      return new ToOriginResponseTarget(this.statusCode, this.headers);
   }
}
