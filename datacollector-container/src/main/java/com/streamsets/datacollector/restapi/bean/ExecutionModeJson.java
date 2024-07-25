package com.streamsets.datacollector.restapi.bean;

public enum ExecutionModeJson {
   STANDALONE,
   CLUSTER,
   CLUSTER_BATCH,
   CLUSTER_YARN_STREAMING,
   SLAVE,
   EDGE,
   EMR_BATCH,
   BATCH,
   STREAMING,
   SNOWPARK;

   // $FF: synthetic method
   private static ExecutionModeJson[] $values() {
      return new ExecutionModeJson[]{STANDALONE, CLUSTER, CLUSTER_BATCH, CLUSTER_YARN_STREAMING, SLAVE, EDGE, EMR_BATCH, BATCH, STREAMING, SNOWPARK};
   }
}
