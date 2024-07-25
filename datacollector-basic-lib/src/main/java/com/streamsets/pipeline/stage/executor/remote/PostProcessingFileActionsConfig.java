package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.config.WholeFileExistsActionChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;

public class PostProcessingFileActionsConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "File Name Expression",
      description = "File Name Expression",
      defaultValue = "${record:value('/filepath')}",
      group = "ACTION",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String filePath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Task",
      description = "Task to be performed",
      defaultValue = "DELETE_FILE",
      group = "ACTION",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(PostProcessingFileActionChooserValues.class)
   public PostProcessingFileAction actionType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Target Directory",
      description = "Directory to move the file to. Enter a location relative to the configured user's FTP/SFTP root",
      group = "ACTION",
      dependsOn = "actionType",
      triggeredByValue = {"MOVE_FILE"},
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String targetDir;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "File Exists Action",
      description = "Action to perform if file already exists in the target directory",
      defaultValue = "OVERWRITE",
      group = "ACTION",
      dependsOn = "actionType",
      triggeredByValue = {"MOVE_FILE"},
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(WholeFileExistsActionChooserValues.class)
   public WholeFileExistsAction fileExistsAction;

   public PostProcessingFileActionsConfig() {
      this.actionType = PostProcessingFileAction.DELETE_FILE;
      this.fileExistsAction = WholeFileExistsAction.OVERWRITE;
   }
}
