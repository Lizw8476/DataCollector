package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.Field;

public class MappedField {
   private final String path;
   private final Field value;

   MappedField(String path, Field value) {
      this.path = path;
      this.value = value;
   }

   String getPath() {
      return this.path;
   }

   Field getValue() {
      return this.value;
   }
}
