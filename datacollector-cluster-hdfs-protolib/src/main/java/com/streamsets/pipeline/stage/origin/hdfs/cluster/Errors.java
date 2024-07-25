package com.streamsets.pipeline.stage.origin.hdfs.cluster;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   HADOOPFS_00("Hadoop UserGroupInformation reports '{}' authentication, it should be '{}'"),
   HADOOPFS_02("Hadoop FS URI must start with <scheme>://<path>"),
   HADOOPFS_08("Cannot parse record '{}': {}"),
   HADOOPFS_09("Cannot obtain splits for '{}': {}"),
   HADOOPFS_10("Hadoop FS location doesn't exist: '{}'"),
   HADOOPFS_11("Cannot connect to the filesystem. Check if the Hadoop FS location: '{}' is valid or not: '{}'"),
   HADOOPFS_19("Hadoop FS URI is not set and is also not available through the cluster configs"),
   HADOOPFS_13("Authority of URI cannot be null"),
   HADOOPFS_15("Hadoop FS location is not a directory: '{}'"),
   HADOOPFS_16("Error reading file '{}' due to '{}'"),
   HADOOPFS_17("Directory '{}' doesn't have any files"),
   HADOOPFS_18("No directories specified"),
   HADOOPFS_22("Invalid URI '{}': {}"),
   HADOOPFS_25("Hadoop configuration directory '{}' does not exist"),
   HADOOPFS_26("Hadoop configuration directory '{}' is not a directory"),
   HADOOPFS_27("Hadoop configuration file '{}'  is not a file"),
   HADOOPFS_28("Could not resolve the default Kerberos realm, you must set the 'dfs.namenode.kerberos.principal' property to the Hadoop FS principal name: {}"),
   HADOOPFS_29("Hadoop configuration directory '{}' (resolved to '{}') is not inside SDC resources directory '{}'."),
   HADOOPFS_30("Hadoop configuration file '{}' does not exist"),
   HADOOPFS_31("Hadoop configuration dir with config files core-site.xml, hdfs-site.xml, yarn-site.xml and mapred-site.xml is required"),
   HADOOPFS_32("Lines to Skip is not applicable for Cluster Batch Mode and should be set to 0");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{HADOOPFS_00, HADOOPFS_02, HADOOPFS_08, HADOOPFS_09, HADOOPFS_10, HADOOPFS_11, HADOOPFS_19, HADOOPFS_13, HADOOPFS_15, HADOOPFS_16, HADOOPFS_17, HADOOPFS_18, HADOOPFS_22, HADOOPFS_25, HADOOPFS_26, HADOOPFS_27, HADOOPFS_28, HADOOPFS_29, HADOOPFS_30, HADOOPFS_31, HADOOPFS_32};
   }
}
