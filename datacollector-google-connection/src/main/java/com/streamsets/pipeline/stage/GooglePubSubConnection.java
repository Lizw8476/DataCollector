package com.streamsets.pipeline.stage;

import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.stage.common.AbstractGoogleConnection;
import com.streamsets.pipeline.stage.common.GoogleConnectionGroups;

@ConnectionDef(
   label = "Google Pub Sub",
   type = "STREAMSETS_GOOGLE_PUB_SUB",
   description = "Connects to Google Pub Sub",
   version = 1,
   upgraderDef = "upgrader/GooglePubSubConnection.yaml",
   supportedEngines = {ConnectionEngine.COLLECTOR, ConnectionEngine.TRANSFORMER}
)
@LimitedPrivate
@Unstable
@ConfigGroups(GoogleConnectionGroups.class)
public class GooglePubSubConnection extends AbstractGoogleConnection {
   public static final String TYPE = "STREAMSETS_GOOGLE_PUB_SUB";
}
