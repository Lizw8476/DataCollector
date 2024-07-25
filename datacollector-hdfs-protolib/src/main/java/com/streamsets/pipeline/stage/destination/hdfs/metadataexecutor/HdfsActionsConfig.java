package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

public class HdfsActionsConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CHANGE_EXISTING_FILE",
      label = "Task",
      description = "Task that should be performed.",
      group = "TASKS",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(TaskTypeChooserValues.class)
   public TaskType taskType;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${record:value('/filepath')}",
      label = "File Path",
      description = "Full path to the file on which the metadata operations should be executed.",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String filePath;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Move File",
      description = "Moves the file to a different directory. The file name won't be changed.",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CHANGE_EXISTING_FILE"}
)}
   )
   public boolean shouldMoveFile;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/new/location/",
      label = "New Location",
      description = "New location where the file should be moved to. File name will be preserved.",
      displayPosition = 115,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependsOn = "shouldMoveFile",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String newLocation;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Rename",
      description = "Renames the file to a different file name.",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CHANGE_EXISTING_FILE"}
)}
   )
   public boolean shouldRename;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "differentName.txt",
      label = "New name",
      description = "New name for the file.",
      displayPosition = 125,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependsOn = "shouldRename",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String newName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Set Ownership",
      description = "Set to change owner and group of the file.",
      displayPosition = 130,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CHANGE_EXISTING_FILE", "CREATE_EMPTY_FILE"}
)}
   )
   public boolean shouldChangeOwnership;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "new_owner",
      label = "New Owner",
      displayPosition = 135,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependsOn = "shouldChangeOwnership",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String newOwner;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "new_group",
      label = "New Group",
      displayPosition = 140,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependsOn = "shouldChangeOwnership",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String newGroup;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Set Permissions",
      description = "Set to override files permissions.",
      displayPosition = 145,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CHANGE_EXISTING_FILE", "CREATE_EMPTY_FILE"}
)}
   )
   public boolean shouldSetPermissions;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "700",
      label = "New Permissions",
      description = "Permissions in either in octal or symbolic format.",
      displayPosition = 150,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependsOn = "shouldSetPermissions",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String newPermissions;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Set ACLs",
      description = "Set to set extended access attributes.",
      displayPosition = 155,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CHANGE_EXISTING_FILE", "CREATE_EMPTY_FILE"}
)}
   )
   public boolean shouldSetAcls;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "user::rwx,user:foo:rw-,group::r--,other::---",
      label = "New ACLs",
      description = "List of ACLs separated by commas.",
      displayPosition = 160,
      displayMode = DisplayMode.BASIC,
      group = "TASKS",
      dependsOn = "shouldSetAcls",
      triggeredByValue = {"true"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String newAcls;

   public HdfsActionsConfig() {
      this.taskType = TaskType.CHANGE_EXISTING_FILE;
   }

   public void init(Stage.Context context, String prefix, List issues) {
      if (this.shouldSetPermissions && this.shouldSetAcls) {
         issues.add(context.createConfigIssue(Groups.TASKS.name(), null, HdfsMetadataErrors.HDFS_METADATA_006, new Object[0]));
      }

   }

   public void destroy() {
   }
}
