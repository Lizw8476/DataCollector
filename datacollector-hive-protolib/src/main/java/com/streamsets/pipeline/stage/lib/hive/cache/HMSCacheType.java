package com.streamsets.pipeline.stage.lib.hive.cache;

public enum HMSCacheType {
   TBLPROPERTIES_INFO(new TBLPropertiesInfoCacheSupport()),
   TYPE_INFO(new TypeInfoCacheSupport()),
   PARTITION_VALUE_INFO(new PartitionInfoCacheSupport()),
   AVRO_SCHEMA_INFO(new AvroSchemaInfoCacheSupport());

   HMSCacheSupport support;

   private HMSCacheType(HMSCacheSupport support) {
      this.support = support;
   }

   public HMSCacheSupport getSupport() {
      return this.support;
   }

   // $FF: synthetic method
   private static HMSCacheType[] $values() {
      return new HMSCacheType[]{TBLPROPERTIES_INFO, TYPE_INFO, PARTITION_VALUE_INFO, AVRO_SCHEMA_INFO};
   }
}
