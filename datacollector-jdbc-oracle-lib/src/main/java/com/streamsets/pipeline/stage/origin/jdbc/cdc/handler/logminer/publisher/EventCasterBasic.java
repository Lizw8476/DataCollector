package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class EventCasterBasic extends EventCaster {
   protected static final String PREFIX = "oracle.cdc.";

   public String prefix() {
      return "oracle.cdc.";
   }

   public String statementLabel() {
      return EventCasterBasic.HeaderLabel.STATEMENT.label;
   }

   public String instantLabel() {
      return EventCasterBasic.HeaderLabel.INSTANT.label;
   }

   public String actionValue(MinedTableEventTask task) {
      return task.getBasic();
   }

   public EventCasterBasic(OracleCDCOriginRealm realm) {
      super(realm);
   }

   protected static enum HeaderLabel {
      STATEMENT("ddl"),
      INSTANT("timestamp");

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
