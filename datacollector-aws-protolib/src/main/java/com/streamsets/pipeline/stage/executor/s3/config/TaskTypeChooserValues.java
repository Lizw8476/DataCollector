package com.streamsets.pipeline.stage.executor.s3.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TaskTypeChooserValues extends BaseEnumChooserValues {
   public TaskTypeChooserValues() {
      super(TaskType.class);
   }
}
