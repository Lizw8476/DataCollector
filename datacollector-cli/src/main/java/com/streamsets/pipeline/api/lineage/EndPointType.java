package com.streamsets.pipeline.api.lineage;

import com.streamsets.pipeline.api.Label;

public enum EndPointType implements Label {
   JDBC("JDBC"),
   HDFS("HDFS"),
   HIVE("HIVE"),
   KAFKA("KAFKA"),
   KUDU("KUDU"),
   HBASE("HBASE"),
   LOCAL_FS("LOCAL_FS"),
   DEVDATA("DEVDATA"),
   OTHER("OTHER"),
   HTTP("HTTP"),
   S3("S3"),
   FTP("FTP"),
   SQS("SQS"),
   KINESIS("KINESIS"),
   GCP("GCP"),
   DATABRICKS("DATABRICKS"),
   JMS("JMS"),
   COUCHBASE("COUCHBASE");

   private String label;

   private EndPointType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EndPointType[] $values() {
      return new EndPointType[]{JDBC, HDFS, HIVE, KAFKA, KUDU, HBASE, LOCAL_FS, DEVDATA, OTHER, HTTP, S3, FTP, SQS, KINESIS, GCP, DATABRICKS, JMS, COUCHBASE};
   }
}
