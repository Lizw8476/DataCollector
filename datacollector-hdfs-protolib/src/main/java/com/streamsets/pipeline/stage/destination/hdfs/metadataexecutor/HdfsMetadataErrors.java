package com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum HdfsMetadataErrors implements ErrorCode {
   HDFS_METADATA_000("Error when applying metadata changes: {}"),
   HDFS_METADATA_001("Could not resolve the default Kerberos realm, you must set the 'dfs.namenode.kerberos.principal' property to the HDFS principal name: {}"),
   HDFS_METADATA_002("Hadoop configuration directory '{}' does not exist"),
   HDFS_METADATA_003("Hadoop configuration directory '{}' is not a directory"),
   HDFS_METADATA_004("Hadoop configuration file '{}' is not a file"),
   HDFS_METADATA_005("Failed to configure or connect to the Hadoop file system: {}"),
   HDFS_METADATA_006("Can't set permissions and ACLs at the same time. Use ACLs to set standard permissions as well."),
   HDFS_METADATA_007("Invalid EL expression: {}");

   private final String msg;

   private HdfsMetadataErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static HdfsMetadataErrors[] $values() {
      return new HdfsMetadataErrors[]{HDFS_METADATA_000, HDFS_METADATA_001, HDFS_METADATA_002, HDFS_METADATA_003, HDFS_METADATA_004, HDFS_METADATA_005, HDFS_METADATA_006, HDFS_METADATA_007};
   }
}
