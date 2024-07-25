package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ExecutionModeChooserValues extends BaseEnumChooserValues {
   public ExecutionModeChooserValues() {
      super(new ExecutionMode[]{ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH, ExecutionMode.BATCH, ExecutionMode.STREAMING, ExecutionMode.SNOWPARK});
   }
}
