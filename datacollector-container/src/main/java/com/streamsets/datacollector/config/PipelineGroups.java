package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.Label;

public enum PipelineGroups implements Label {
   CLUSTER("Cluster"),
   PARAMETERS("Parameters"),
   NOTIFICATIONS("Notifications"),
   BAD_RECORDS("Error Records"),
   STATS("Statistics"),
   EMR("EMR"),
   DATAPROC("Dataproc"),
   ADVANCED("Advanced");

   public static final String EMR_GROUP_NAME = "EMR";
   public static final String CLUSTER_GROUP_NAME = "CLUSTER";
   public static final String BOOTSTRAP_ACTIONS_NAME = "BOOTSTRAP_ACTIONS";
   private final String label;

   private PipelineGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PipelineGroups[] $values() {
      return new PipelineGroups[]{CLUSTER, PARAMETERS, NOTIFICATIONS, BAD_RECORDS, STATS, EMR, DATAPROC, ADVANCED};
   }
}
