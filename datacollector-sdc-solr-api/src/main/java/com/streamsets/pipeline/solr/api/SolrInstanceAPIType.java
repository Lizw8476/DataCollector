package com.streamsets.pipeline.solr.api;

public enum SolrInstanceAPIType {
   SINGLE_NODE,
   SOLR_CLOUD;

   // $FF: synthetic method
   private static SolrInstanceAPIType[] $values() {
      return new SolrInstanceAPIType[]{SINGLE_NODE, SOLR_CLOUD};
   }
}
