package com.streamsets.pipeline.stage.origin.scripting;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.stage.origin.scripting.config.ScriptSourceConfigBean;

public abstract class AbstractScriptingDSource extends DPushSource {
   @ConfigDefBean
   public ScriptSourceConfigBean scriptConf;
}
