package com.streamsets.pipeline.stage.origin.mongodb;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OffsetFieldType implements Label {
   OBJECTID("ObjectId"),
   STRING("String"),
   DATE("Date");

   private final String label;

   private OffsetFieldType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OffsetFieldType[] $values() {
      return new OffsetFieldType[]{OBJECTID, STRING, DATE};
   }
}
