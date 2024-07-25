package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.Field.Type;

public enum OutputType implements Label {
   MAP("MAP", Type.MAP.name()),
   LIST_MAP("LIST_MAP", Type.LIST_MAP.name());

   String label;
   Field.Type type;

   private OutputType(String label, String type) {
      this.label = label;
      this.type = Type.valueOf(type);
   }

   public String getLabel() {
      return this.label;
   }

   public Field.Type getType() {
      return this.type;
   }

   // $FF: synthetic method
   private static OutputType[] $values() {
      return new OutputType[]{MAP, LIST_MAP};
   }
}
