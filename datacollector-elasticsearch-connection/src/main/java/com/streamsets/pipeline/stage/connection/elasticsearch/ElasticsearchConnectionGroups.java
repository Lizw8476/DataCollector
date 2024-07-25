package com.streamsets.pipeline.stage.connection.elasticsearch;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum ElasticsearchConnectionGroups implements Label {
   ELASTIC_SEARCH("Elasticsearch"),
   SECURITY("Security");

   private final String label;

   private ElasticsearchConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ElasticsearchConnectionGroups[] $values() {
      return new ElasticsearchConnectionGroups[]{ELASTIC_SEARCH, SECURITY};
   }
}
