package com.streamsets.pipeline.stage.conf;

public enum DataLakeConnectionProtocol {
   ABFS_PROTOCOL("abfs://"),
   ABFS_PROTOCOL_SECURE("abfss://"),
   ADL_PROTOCOL_SECURE("adl://");

   private final String protocol;

   private DataLakeConnectionProtocol(String protocol) {
      this.protocol = protocol;
   }

   public String getProtocol() {
      return this.protocol;
   }

   // $FF: synthetic method
   private static DataLakeConnectionProtocol[] $values() {
      return new DataLakeConnectionProtocol[]{ABFS_PROTOCOL, ABFS_PROTOCOL_SECURE, ADL_PROTOCOL_SECURE};
   }
}
