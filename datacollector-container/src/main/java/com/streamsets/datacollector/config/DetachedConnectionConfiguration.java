package com.streamsets.datacollector.config;

import com.streamsets.datacollector.validation.DetachedConnectionValidator;
import com.streamsets.datacollector.validation.Issues;

public class DetachedConnectionConfiguration {
   public static final int CURRENT_VERSION = 1;
   int schemaVersion;
   ConnectionConfiguration connectionConfiguration;
   int latestAvailableVersion;
   Issues issues;

   public DetachedConnectionConfiguration() {
      this(1, null);
   }

   public DetachedConnectionConfiguration(ConnectionConfiguration connectionConfiguration) {
      this(1, connectionConfiguration);
   }

   public DetachedConnectionConfiguration(int schemaVersion, ConnectionConfiguration connectionConfiguration) {
      this.schemaVersion = schemaVersion;
      this.connectionConfiguration = connectionConfiguration;
   }

   public int getSchemaVersion() {
      return this.schemaVersion;
   }

   public ConnectionConfiguration getConnectionConfiguration() {
      return this.connectionConfiguration;
   }

   public Issues getIssues() {
      return this.issues;
   }

   public void setValidation(DetachedConnectionValidator validation) {
      this.issues = validation.getIssues();
   }

   public int getLatestAvailableVersion() {
      return this.latestAvailableVersion;
   }

   public void setLatestAvailableVersion(int latestAvailableVersion) {
      this.latestAvailableVersion = latestAvailableVersion;
   }
}
