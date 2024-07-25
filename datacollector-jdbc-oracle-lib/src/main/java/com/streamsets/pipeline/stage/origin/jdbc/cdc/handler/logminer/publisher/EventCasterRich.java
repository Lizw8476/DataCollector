package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class EventCasterRich extends EventCaster {
   protected static final String PREFIX = "";

   public String prefix() {
      return "";
   }

   public String statementLabel() {
      return EventCasterRich.HeaderLabel.STATEMENT.label;
   }

   public String instantLabel() {
      return EventCasterRich.HeaderLabel.INSTANT.label;
   }

   public String actionValue(MinedTableEventTask task) {
      return task.getRich();
   }

   public EventCasterRich(OracleCDCOriginRealm realm) {
      super(realm);
   }

   protected static enum HeaderLabel {
      STATEMENT("statement"),
      INSTANT("instant");

      private String label;

      private HeaderLabel(String label) {
         this.label = label;
      }

      // $FF: synthetic method
      private static HeaderLabel[] $values() {
         return new HeaderLabel[]{STATEMENT, INSTANT};
      }
   }
}
