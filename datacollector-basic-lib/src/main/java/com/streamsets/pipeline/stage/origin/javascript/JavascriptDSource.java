package com.streamsets.pipeline.stage.origin.javascript;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.scripting.AbstractScriptingDSource;
import com.streamsets.pipeline.stage.origin.scripting.config.Groups;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "JavaScript Scripting",
   description = "Produces record batches using JavaScript script",
   execution = {ExecutionMode.STANDALONE},
   icon = "javascript.png",
   producesEvents = true,
   resetOffset = true,
   flags = {StageBehaviorFlags.USER_CODE_INJECTION},
   onlineHelpRefUrl = "index.html?contextID=task_hnz_nnj_l3b",
   tags = {"JavaScript", "Scripting", "Code"}
)
@ConfigGroups(Groups.class)
public class JavascriptDSource extends AbstractScriptingDSource {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      defaultValueFromResource = "GeneratorOriginScript.js",
      label = "User Script",
      description = "Press F11 (or ESC on Mac OS X) when cursor is in the editor to toggle full screen editing.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "SCRIPT",
      mode = Mode.JAVASCRIPT
   )
   public String script;

   protected PushSource createPushSource() {
      return new JavascriptSource(this.script, this.scriptConf);
   }
}
