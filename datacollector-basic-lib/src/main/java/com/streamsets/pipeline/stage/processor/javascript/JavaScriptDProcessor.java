package com.streamsets.pipeline.stage.processor.javascript;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingMode;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingModeChooserValues;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordTypeValueChooser;
import java.util.Map;

@StageDef(
   version = 4,
   label = "JavaScript Evaluator",
   description = "Processes records using JavaScript",
   icon = "javascript.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   upgrader = JavaScriptProcessorUpgrader.class,
   upgraderDef = "upgrader/JavaScriptDProcessor.yaml",
   producesEvents = true,
   flags = {StageBehaviorFlags.USER_CODE_INJECTION},
   onlineHelpRefUrl = "index.html?contextID=task_mzc_1by_nr"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class JavaScriptDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "BATCH",
      label = "Record Processing Mode",
      description = "If 'Record by Record' the processor takes care of record error handling, if 'Batch by Batch' the JavaScript must take care of record error handling",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "JAVASCRIPT"
   )
   @ValueChooserModel(ProcessingModeChooserValues.class)
   public ProcessingMode processingMode;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      defaultValueFromResource = "default_init_script.js",
      label = "Init Script",
      description = "Place initialization code here. Called on pipeline validate/start.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "JAVASCRIPT",
      mode = Mode.JAVASCRIPT
   )
   public String initScript = "";
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      defaultValueFromResource = "default_script.js",
      label = "Script",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "JAVASCRIPT",
      mode = Mode.JAVASCRIPT
   )
   public String script;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      defaultValueFromResource = "default_destroy_script.js",
      label = "Destroy Script",
      description = "Place cleanup code here. Called on pipeline stop.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "JAVASCRIPT",
      mode = Mode.JAVASCRIPT
   )
   public String destroyScript = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NATIVE_OBJECTS",
      label = "Record Type",
      displayMode = DisplayMode.ADVANCED,
      description = "Record type to use during script execution",
      displayPosition = 10,
      group = "ADVANCED"
   )
   @ValueChooserModel(ScriptRecordTypeValueChooser.class)
   public ScriptRecordType scriptRecordType;
   @ConfigDef(
      required = false,
      defaultValue = "{}",
      type = Type.MAP,
      label = "Parameters in Script",
      description = "Parameters and values for use in script.\nAccess in user script as sdc.userParams.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public Map<String, String> userParams;
   @ConfigDef(
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Script Error as Record Error",
      description = "Handle Scripts errors with the same logic as On Record Error.",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean scriptErrorAsRecordError;

   public JavaScriptDProcessor() {
      this.scriptRecordType = ScriptRecordType.NATIVE_OBJECTS;
   }

   protected Processor createProcessor() {
      return new JavaScriptProcessor(this.processingMode, this.script, this.initScript, this.destroyScript, this.scriptRecordType, this.userParams, this.scriptErrorAsRecordError);
   }
}
