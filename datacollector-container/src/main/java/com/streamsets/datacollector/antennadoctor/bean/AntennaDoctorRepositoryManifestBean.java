package com.streamsets.datacollector.antennadoctor.bean;

import java.util.List;

public class AntennaDoctorRepositoryManifestBean {
   public static final int CURRENT_SCHEMA_VERSION = 1;
   private int schemaVersion;
   private String baseVersion;
   private List updates;

   public int getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(int schemaVersion) {
      this.schemaVersion = schemaVersion;
   }

   public String getBaseVersion() {
      return this.baseVersion;
   }

   public void setBaseVersion(String baseVersion) {
      this.baseVersion = baseVersion;
   }

   public List getUpdates() {
      return this.updates;
   }

   public void setUpdates(List updates) {
      this.updates = updates;
   }
}
