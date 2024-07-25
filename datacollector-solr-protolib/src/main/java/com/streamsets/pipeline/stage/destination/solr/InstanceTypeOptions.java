package com.streamsets.pipeline.stage.destination.solr;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum InstanceTypeOptions implements Label {
   SINGLE_NODE("Single Node", SolrInstanceType.SINGLE_NODE),
   SOLR_CLOUD("SolrCloud", SolrInstanceType.SOLR_CLOUD);

   private final String label;
   private SolrInstanceType instanceType;

   private InstanceTypeOptions(String label, SolrInstanceType instanceType) {
      this.label = label;
      this.instanceType = instanceType;
   }

   public String getLabel() {
      return this.label;
   }

   public SolrInstanceType getInstanceType() {
      return this.instanceType;
   }

   // $FF: synthetic method
   private static InstanceTypeOptions[] $values() {
      return new InstanceTypeOptions[]{SINGLE_NODE, SOLR_CLOUD};
   }
}
