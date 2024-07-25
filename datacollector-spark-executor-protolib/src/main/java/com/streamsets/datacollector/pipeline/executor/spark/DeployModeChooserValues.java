package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DeployModeChooserValues extends BaseEnumChooserValues {
   public DeployModeChooserValues() {
      super(DeployMode.class);
   }
}
