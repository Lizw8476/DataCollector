package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class SparkClusterTypeChooserValues extends BaseEnumChooserValues {
   public SparkClusterTypeChooserValues() {
      super(new SparkClusterType[]{SparkClusterType.AZURE_HD_INSIGHT, SparkClusterType.CDE, SparkClusterType.DATABRICKS, SparkClusterType.DATAPROC, SparkClusterType.EMR, SparkClusterType.EMR_SERVERLESS, SparkClusterType.LOCAL, SparkClusterType.SQL_SERVER_BIG_DATA_CLUSTER, SparkClusterType.STANDALONE_SPARK_CLUSTER, SparkClusterType.YARN});
   }
}
