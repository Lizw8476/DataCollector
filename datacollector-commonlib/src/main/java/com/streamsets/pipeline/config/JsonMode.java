package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.ext.json.Mode;

@GenerateResourceBundle
public enum JsonMode implements Label {
   ARRAY_OBJECTS("JSON array of objects", Mode.ARRAY_OBJECTS),
   MULTIPLE_OBJECTS("Multiple JSON objects", Mode.MULTIPLE_OBJECTS);

   private final String label;
   private final Mode format;

   private JsonMode(String label, Mode format) {
      this.label = label;
      this.format = format;
   }

   public String getLabel() {
      return this.label;
   }

   public Mode getFormat() {
      return this.format;
   }

   // $FF: synthetic method
   private static JsonMode[] $values() {
      return new JsonMode[]{ARRAY_OBJECTS, MULTIPLE_OBJECTS};
   }
}
