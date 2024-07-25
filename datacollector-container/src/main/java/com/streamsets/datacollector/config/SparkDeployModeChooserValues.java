package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SparkDeployModeChooserValues extends BaseEnumChooserValues {
   public SparkDeployModeChooserValues() {
      super(SparkDeployMode.class);
   }
}
