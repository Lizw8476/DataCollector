package com.streamsets.pipeline.stage.origin.groovy;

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
   label = "Groovy Scripting",
   description = "Produces record batches using Groovy script",
   execution = {ExecutionMode.STANDALONE},
   icon = "groovy.png",
   producesEvents = true,
   resetOffset = true,
   flags = {StageBehaviorFlags.USER_CODE_INJECTION},
   onlineHelpRefUrl = "index.html?contextID=task_xxs_5kj_l3b",
   tags = {"Groovy", "Scripting", "Code"}
)
@ConfigGroups(Groups.class)
public class GroovyDSource extends AbstractScriptingDSource {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      defaultValueFromResource = "GeneratorOriginScript.groovy",
      label = "User Script",
      description = "Press F11 (or ESC on Mac OS X) when cursor is in the editor to toggle full screen editing.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "SCRIPT",
      mode = Mode.GROOVY
   )
   public String script;

   protected PushSource createPushSource() {
      return new GroovySource(this.script, this.scriptConf);
   }
}
