package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class LogLevelChooserValues extends BaseEnumChooserValues {
   public LogLevelChooserValues() {
      super(LogLevel.class);
   }
}
