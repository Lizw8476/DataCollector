package com.streamsets.pipeline.stage.destination.solr;

public enum SolrInstanceType {
   SINGLE_NODE,
   SOLR_CLOUD;

   // $FF: synthetic method
   private static SolrInstanceType[] $values() {
      return new SolrInstanceType[]{SINGLE_NODE, SOLR_CLOUD};
   }
}
