package com.streamsets.pipeline.stage.destination.solr;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class SolrFieldMappingConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Field Path",
      description = "The field-path in the incoming record to output.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String field;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "field",
      label = "Solr Field Name",
      description = "The Solr field name to write this field to.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String solrFieldName;

   public SolrFieldMappingConfig(String field, String solrFieldName) {
      this.field = field;
      this.solrFieldName = solrFieldName;
   }

   public SolrFieldMappingConfig() {
   }

   public boolean equals(String fieldName) {
      return this.field.equals(fieldName);
   }
}
