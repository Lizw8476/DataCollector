package com.streamsets.datacollector.bundles;

public enum BundleType {
   SUPPORT("sdc.supportBundle", false, "", "bundle_"),
   STATS("sdc.usageStats", true, "stats/", "stats_");

   private final String tag;
   private final boolean anonymizeMetadata;
   private final String pathPrefix;
   private final String namePrefix;

   private BundleType(String tag, boolean anonymizeMetadata, String pathPrefix, String namePrefix) {
      this.tag = tag;
      this.anonymizeMetadata = anonymizeMetadata;
      this.pathPrefix = pathPrefix;
      this.namePrefix = namePrefix;
   }

   public String getTag() {
      return this.tag;
   }

   public boolean isAnonymizeMetadata() {
      return this.anonymizeMetadata;
   }

   public String getPathPrefix() {
      return this.pathPrefix;
   }

   public String getNamePrefix() {
      return this.namePrefix;
   }

   // $FF: synthetic method
   private static BundleType[] $values() {
      return new BundleType[]{SUPPORT, STATS};
   }
}
