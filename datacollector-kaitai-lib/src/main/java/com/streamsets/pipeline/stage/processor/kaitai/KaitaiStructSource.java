package com.streamsets.pipeline.stage.processor.kaitai;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum KaitaiStructSource implements Label {
   FILE_PATH("In Specified .ksy File"),
   INLINE("In Property");

   private final String label;

   private KaitaiStructSource(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static KaitaiStructSource[] $values() {
      return new KaitaiStructSource[]{FILE_PATH, INLINE};
   }
}
