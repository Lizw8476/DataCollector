package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.mongodb.CursorType;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CappedCursorType implements Label {
   NONTAILABLE("Normal", CursorType.NonTailable),
   TAILABLE("Tailable", CursorType.Tailable),
   TAILABLE_AWAIT("Tailable Await", CursorType.TailableAwait);

   private final String label;
   private final CursorType mongoCursorType;

   private CappedCursorType(String label, CursorType type) {
      this.label = label;
      this.mongoCursorType = type;
   }

   public String getLabel() {
      return this.label;
   }

   public CursorType getMongoCursorType() {
      return this.mongoCursorType;
   }

   // $FF: synthetic method
   private static CappedCursorType[] $values() {
      return new CappedCursorType[]{NONTAILABLE, TAILABLE, TAILABLE_AWAIT};
   }
}
