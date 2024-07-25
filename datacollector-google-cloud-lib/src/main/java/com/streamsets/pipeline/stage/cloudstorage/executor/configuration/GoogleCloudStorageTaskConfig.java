package com.streamsets.pipeline.stage.cloudstorage.executor.configuration;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.cloudstorage.executor.domain.TaskType;
import com.streamsets.pipeline.stage.cloudstorage.executor.domain.TaskTypeChooserValues;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GoogleCloudStorageTaskConfig {
   public static final String BEAN_NAME = "taskConfig";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Task",
      description = "Task to perform.",
      group = "#0",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      defaultValue = "CHANGE_OBJECT"
   )
   @ValueChooserModel(TaskTypeChooserValues.class)
   public TaskType task;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bucket",
      description = "Bucket of the object to create.",
      group = "#0",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"CREATE_OBJECT", "CHANGE_OBJECT"}
)}
   )
   public String bucket;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Object",
      description = "Path of object to create.",
      group = "#0",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"CREATE_OBJECT", "CHANGE_OBJECT"}
)}
   )
   public String object;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Content",
      description = "Content to store inside the new object.",
      group = "#0",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"CREATE_OBJECT"}
)}
   )
   public String content;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Source Bucket",
      description = "Bucket of the source object.",
      group = "#0",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"COPY_OBJECT", "MOVE_OBJECT"}
)}
   )
   public String sourceBucket;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Source Object",
      description = "Path of the source object.",
      group = "#0",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"COPY_OBJECT", "MOVE_OBJECT"}
)}
   )
   public String sourceObject;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Target Bucket",
      description = "Bucket of the target object.",
      group = "#0",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"COPY_OBJECT", "MOVE_OBJECT"}
)}
   )
   public String targetBucket;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Target Object",
      description = "Path of the target object.",
      group = "#0",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"COPY_OBJECT", "MOVE_OBJECT"}
)}
   )
   public String targetObject;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Metadata",
      description = "Add/edit object metadata.",
      group = "#0",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      dependencies = {@Dependency(
   configName = "task",
   triggeredByValues = {"CREATE_OBJECT", "CHANGE_OBJECT", "COPY_OBJECT", "MOVE_OBJECT"}
)}
   )
   public Map<String, String> metadata;

   public GoogleCloudStorageTaskConfig() {
      this.task = TaskType.CHANGE_OBJECT;
      this.metadata = new LinkedHashMap();
   }

   public void init(Stage.Context context, List issues) {
   }

   public void destroy() {
   }
}
