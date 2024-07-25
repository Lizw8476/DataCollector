package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.event.Event;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.schema.Table;

public class EnrichedEvent {
   private final Event event;
   private final Table table;
   private final SourceOffset offset;

   public EnrichedEvent(Event event, Table table, SourceOffset offset) {
      this.event = event;
      this.table = table;
      this.offset = offset;
   }

   public Event getEvent() {
      return this.event;
   }

   public Table getTable() {
      return this.table;
   }

   public SourceOffset getOffset() {
      return this.offset;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder("EnrichedEvent{");
      sb.append("event=").append(this.event);
      sb.append(", table=").append(this.table);
      sb.append(", offset=").append(this.offset);
      sb.append('}');
      return sb.toString();
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         EnrichedEvent that;
         label41: {
            that = (EnrichedEvent)o;
            if (this.event != null) {
               if (this.event.equals(that.event)) {
                  break label41;
               }
            } else if (that.event == null) {
               break label41;
            }

            return false;
         }

         if (this.table != null) {
            if (this.table.equals(that.table)) {
               return this.offset != null ? this.offset.equals(that.offset) : that.offset == null;
            }
         } else if (that.table == null) {
            return this.offset != null ? this.offset.equals(that.offset) : that.offset == null;
         }

         return false;
      } else {
         return false;
      }
   }

   public int hashCode() {
      int result = this.event != null ? this.event.hashCode() : 0;
      result = 31 * result + (this.table != null ? this.table.hashCode() : 0);
      result = 31 * result + (this.offset != null ? this.offset.hashCode() : 0);
      return result;
   }
}
