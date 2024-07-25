package com.streamsets.pipeline.stage.common.emr;

import com.streamsets.pipeline.api.Label;

public enum EmrClusterOption implements Label {
   EXISTING_CLUSTER("Existing Cluster"),
   PROVISION_CLUSTER("Provision New Cluster"),
   AWS_SERVICE_CATALOG("AWS Service Catalog");

   private final String label;

   private EmrClusterOption(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static EmrClusterOption[] $values() {
      return new EmrClusterOption[]{EXISTING_CLUSTER, PROVISION_CLUSTER, AWS_SERVICE_CATALOG};
   }
}
