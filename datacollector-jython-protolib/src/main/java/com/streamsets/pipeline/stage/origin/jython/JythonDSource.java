package com.streamsets.pipeline.stage.origin.jython;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.scripting.AbstractScriptingDSource;
import com.streamsets.pipeline.stage.origin.scripting.config.Groups;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Jython Scripting",
   description = "Produces record batches using Jython script",
   execution = {ExecutionMode.STANDALONE},
   icon = "jython.png",
   producesEvents = true,
   resetOffset = true,
   flags = {StageBehaviorFlags.USER_CODE_INJECTION},
   onlineHelpRefUrl = "index.html?contextID=task_ptn_xnj_l3b",
   tags = {"Jython", "Scripting", "Code"}
)
@ConfigGroups(Groups.class)
public class JythonDSource extends AbstractScriptingDSource {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      defaultValueFromResource = "GeneratorOriginScript.py",
      label = "User Script",
      description = "Press F11 (or ESC on Mac OS X) when cursor is in the editor to toggle full screen editing.",
      displayPosition = 10,
      group = "SCRIPT",
      mode = Mode.PYTHON
   )
   public String script;

   protected PushSource createPushSource() {
      return new JythonSource(this.script, this.scriptConf);
   }
}
