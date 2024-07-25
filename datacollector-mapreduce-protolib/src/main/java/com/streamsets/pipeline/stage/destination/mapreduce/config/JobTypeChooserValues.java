package com.streamsets.pipeline.stage.destination.mapreduce.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class JobTypeChooserValues extends BaseEnumChooserValues {
   public JobTypeChooserValues() {
      super(JobType.class);
   }
}
