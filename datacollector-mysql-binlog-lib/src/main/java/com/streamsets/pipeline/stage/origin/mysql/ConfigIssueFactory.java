package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.Source;

public class ConfigIssueFactory {
   private final Source.Context context;

   public ConfigIssueFactory(Source.Context context) {
      this.context = context;
   }

   public ConfigIssue create(String name, String config, Errors error, Object... args) {
      return this.context.createConfigIssue(name, config, error, args);
   }
}
