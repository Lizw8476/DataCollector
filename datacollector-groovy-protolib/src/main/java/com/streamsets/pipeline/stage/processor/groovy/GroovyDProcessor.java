package com.streamsets.pipeline.stage.processor.groovy;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingMode;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingModeChooserValues;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordTypeValueChooser;
import java.util.Map;

@StageDef(
   version = 3,
   label = "Groovy Evaluator",
   description = "Processes records using Groovy",
   icon = "groovy.png",
   producesEvents = true,
   flags = {StageBehaviorFlags.USER_CODE_INJECTION},
   upgrader = GroovyProcessorUpgrader.class,
   upgraderDef = "upgrader/GroovyDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_asl_bpt_gv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class GroovyDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "BATCH",
      label = "Record Processing Mode",
      description = "If 'Record by Record' the processor takes care of record error handling, if 'Record batch' the Groovy script must take care of record error handling",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "GROOVY"
   )
   @ValueChooserModel(ProcessingModeChooserValues.class)
   public ProcessingMode processingMode;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Init Script",
      defaultValueFromResource = "default_init_script.groovy",
      description = "Place initialization code here. Called on pipeline validate/start.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "GROOVY",
      mode = Mode.GROOVY,
      evaluation = Evaluation.EXPLICIT
   )
   public String initScript = "";
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      defaultValueFromResource = "default_script.groovy",
      label = "Script",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "GROOVY",
      mode = Mode.GROOVY,
      evaluation = Evaluation.EXPLICIT
   )
   public String script;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      defaultValueFromResource = "default_destroy_script.groovy",
      label = "Destroy Script",
      description = "Place cleanup code here. Called on pipeline stop.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "GROOVY",
      mode = Mode.GROOVY,
      evaluation = Evaluation.EXPLICIT
   )
   public String destroyScript = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NATIVE_OBJECTS",
      label = "Record Type",
      description = "Record type to use during script execution",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(ScriptRecordTypeValueChooser.class)
   public ScriptRecordType scriptRecordType;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable invokedynamic Compiler Option",
      description = "May improve or worsen script performance depending on use case",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean invokeDynamic;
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

   public GroovyDProcessor() {
      this.scriptRecordType = ScriptRecordType.NATIVE_OBJECTS;
      this.invokeDynamic = false;
   }

   protected Processor createProcessor() {
      String engineName = this.invokeDynamic ? "groovy-sdc-indy" : "groovy-sdc";
      return new GroovyProcessor(this.processingMode, this.script, this.initScript, this.destroyScript, engineName, this.scriptRecordType, this.userParams, this.scriptErrorAsRecordError);
   }
}
