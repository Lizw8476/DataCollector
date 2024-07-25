package com.streamsets.pipeline.stage.destination.tooriginresponse;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import java.util.HashMap;
import java.util.Map;

@StageDef(
   version = 2,
   label = "Send Response to Origin",
   description = "Sends records and the specified status code to a response-enabled origin",
   icon = "response.png",
   upgraderDef = "upgrader/ToOriginResponseDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_mzv_rgp_q2b"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true
)
@GenerateResourceBundle
public class ToOriginResponseDTarget extends DTarget {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Status Code",
      defaultValue = "200",
      description = "Status code to include with the record sent to the response-enabled origin",
      displayPosition = 10
   )
   public int statusCode = 200;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Response Headers",
      description = "Headers to include in the response",
      displayPosition = 20
   )
   public Map headers = new HashMap();

   protected Target createTarget() {
      return new ToOriginResponseTarget(this.statusCode, this.headers);
   }
}
