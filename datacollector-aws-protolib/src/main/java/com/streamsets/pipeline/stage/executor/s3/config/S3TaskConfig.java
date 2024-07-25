package com.streamsets.pipeline.stage.executor.s3.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.Collections;
import java.util.Map;

public class S3TaskConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CHANGE_EXISTING_OBJECT",
      label = "Task",
      description = "Task that should be performed.",
      group = "#0",
      displayPosition = 10
   )
   @ValueChooserModel(TaskTypeChooserValues.class)
   public TaskType taskType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Object",
      description = "Path to object that will be worked on",
      group = "#0",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      displayPosition = 20
   )
   public String objectPath;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Content",
      description = "Content that should be stored inside the newly created object.",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CREATE_NEW_OBJECT"}
)},
      group = "#0",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeNowEL.class},
      displayPosition = 30
   )
   public String content;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Tags",
      description = "Tags that should be added to given object.",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"CHANGE_EXISTING_OBJECT"}
)},
      group = "#0",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeNowEL.class},
      displayPosition = 40
   )
   public Map<String, String> tags;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "New Object Path",
      description = "New path to which the object should be copied.",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"COPY_OBJECT"}
)},
      group = "#0",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeNowEL.class},
      displayPosition = 30
   )
   public String copyTargetLocation;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Delete Original Object",
      description = "Select if the original object should be removed after the copy.",
      dependencies = {@Dependency(
   configName = "taskType",
   triggeredByValues = {"COPY_OBJECT"}
)},
      group = "#0",
      displayPosition = 30
   )
   public boolean dropAfterCopy;

   public S3TaskConfig() {
      this.taskType = TaskType.CHANGE_EXISTING_OBJECT;
      this.tags = Collections.emptyMap();
   }
}
