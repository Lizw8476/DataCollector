package com.streamsets.pipeline.lib.googlecloud;

import com.streamsets.pipeline.api.Label;

public enum Network implements Label {
   AUTO("Auto - VPC created in Auto mode"),
   CUSTOM("Custom - VPC with custom subnets"),
   NONE("Default VPC for project and region");

   private final String label;

   private Network(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Network[] $values() {
      return new Network[]{AUTO, CUSTOM, NONE};
   }
}
