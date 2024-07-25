package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SparkClusterType implements Label {
   AZURE_HD_INSIGHT("Apache Spark for HDInsight"),
   CDE("Cloudera Data Engineering"),
   DATABRICKS("Databricks"),
   DATAPROC("Dataproc"),
   EMR("EMR"),
   EMR_SERVERLESS("EMR Serverless"),
   YARN("Hadoop YARN"),
   KUBERNETES("Kubernetes Cluster"),
   LOCAL("None (local)"),
   STANDALONE_SPARK_CLUSTER("Spark Standalone Cluster"),
   SQL_SERVER_BIG_DATA_CLUSTER("SQL Server 2019 Big Data Cluster");

   private final String label;

   private SparkClusterType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SparkClusterType[] $values() {
      return new SparkClusterType[]{AZURE_HD_INSIGHT, CDE, DATABRICKS, DATAPROC, EMR, EMR_SERVERLESS, YARN, KUBERNETES, LOCAL, STANDALONE_SPARK_CLUSTER, SQL_SERVER_BIG_DATA_CLUSTER};
   }
}
