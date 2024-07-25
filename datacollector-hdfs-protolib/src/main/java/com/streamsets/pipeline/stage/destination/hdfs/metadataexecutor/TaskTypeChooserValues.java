package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TaskTypeChooserValues extends BaseEnumChooserValues {
   public TaskTypeChooserValues() {
      super(TaskType.class);
   }
}
