package com.streamsets.datacollector.lineage;

import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.lineage.LineagePublisher;

public class LineagePublisherContext implements LineagePublisher.Context {
   private final String id;
   private final Configuration configuration;
   private final String confPrefix;

   public LineagePublisherContext(String id, Configuration configuration) {
      this.id = id;
      this.configuration = configuration;
      this.confPrefix = LineagePublisherConstants.configConfig(id);
   }

   public String getId() {
      return this.id;
   }

   public LineagePublisher.ConfigIssue createConfigIssue(ErrorCode errorCode, Object... args) {
      return new ConfigIssueImpl(errorCode, args);
   }

   public String getConfig(String configName) {
      return this.configuration.get(this.confPrefix + configName, null);
   }

   public static class ConfigIssueImpl implements LineagePublisher.ConfigIssue {
      private final ErrorMessage errorMessage;

      public ConfigIssueImpl(ErrorCode errorCode, Object... args) {
         this.errorMessage = new ErrorMessage(errorCode, args);
      }
   }
}
