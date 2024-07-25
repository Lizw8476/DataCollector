package com.streamsets.datacollector.credential.cyberark;

import com.streamsets.pipeline.api.credential.CredentialStore;

class Configuration {
   private final CredentialStore.Context context;

   public Configuration(CredentialStore.Context context) {
      this.context = context;
   }

   public String getId() {
      return this.context.getId();
   }

   public boolean hasName(String name) {
      return this.context.getConfig(name) != null;
   }

   public String get(String name, String defaultValue) {
      String value = this.context.getConfig(name);
      return value != null ? value : defaultValue;
   }

   public long get(String name, long defaultValue) {
      String value = this.context.getConfig(name);
      return value != null ? Long.parseLong(value) : defaultValue;
   }

   public int get(String name, int defaultValue) {
      String value = this.context.getConfig(name);
      return value != null ? Integer.parseInt(value) : defaultValue;
   }

   public boolean get(String name, boolean defaultValue) {
      String value = this.context.getConfig(name);
      return value != null ? Boolean.parseBoolean(value) : defaultValue;
   }

   public String getStreamSetsConfigDir() {
      return this.context.getStreamSetsConfigDir();
   }
}
