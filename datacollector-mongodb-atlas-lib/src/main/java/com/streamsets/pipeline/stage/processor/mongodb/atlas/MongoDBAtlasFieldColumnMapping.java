package com.streamsets.pipeline.stage.processor.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class MongoDBAtlasFieldColumnMapping {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Document Field",
      description = "Field name in document. It allows dot notation for embedded documents. For example 'field1.field2.field3'",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String keyName;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "SDC Field",
      description = "The field in the record to receive the value.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String sdcField;

   public MongoDBAtlasFieldColumnMapping() {
   }

   public MongoDBAtlasFieldColumnMapping(String keyName, String field) {
      this.keyName = keyName;
      this.sdcField = field;
   }
}
