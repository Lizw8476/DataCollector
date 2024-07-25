package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.publisher;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.InitialDatabaseStateEvent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.LogMinerEventType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventAction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event.MinedTableEventTask;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import java.math.BigDecimal;
import java.sql.JDBCType;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class EventCaster implements EventPublisher {
   private final OracleCDCOriginRealm realm;

   public EventCaster(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public abstract String prefix();

   public abstract String statementLabel();

   public abstract String instantLabel();

   public abstract String actionValue(MinedTableEventTask var1);

   public void composeEvent(OracleCDCOriginRealm realm) throws StageError {
      (new InitialDatabaseStateEvent(realm)).cast();
   }

   public EventRecord composeEvent(LogMinerEventType event) {
      return this.getRealm().getContext().createEventRecord(event.getLabel(), 1, ZonedDateTime.now().format(RuntimeConstants.LOCAL_DATETIME_FORMATTER));
   }

   public EventRecord composeEvent(MinedTableEventTask task, MinedTableEventAction action, MinedTableEventOrigin origin, String statement, LocalDateTime instant, BigDecimal change, TableObject table) {
      EventRecord eventRecord = this.getRealm().getContext().createEventRecord(this.actionValue(task), 1, (change == null ? OracleConstants.NO_CHANGE : change).toPlainString());
      eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.ACTION.name(), action.name());
      eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.ORIGIN.name(), origin.name());
      if (instant != null) {
         eventRecord.getHeader().setAttribute(this.prefix() + this.instantLabel(), instant.format(RuntimeConstants.LOCAL_DATETIME_FORMATTER));
      }

      if (change != null) {
         eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.CHANGE.name(), change.toPlainString());
      }

      if (statement != null) {
         eventRecord.getHeader().setAttribute(this.prefix() + this.statementLabel(), statement);
      }

      eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.SCHEMA.name(), table.getSchema());
      eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.TABLE.name(), table.getName());
      eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.OBJECT.name(), table.getObject().toString());
      eventRecord.getHeader().setAttribute(this.prefix() + EventCaster.HeaderLabels.TIME.name(), ZonedDateTime.now().format(RuntimeConstants.LOCAL_DATETIME_FORMATTER));
      if (task != MinedTableEventTask.TRUNCATED) {
         Map fields = new LinkedHashMap();
         table.getColumns().values().forEach((column) -> {
            String type = JDBCType.OTHER.getName();
            if (column.getVariety() != null && column.getVariety().getJdbc() != null) {
               type = column.getVariety().getJdbc().getName();
            }

            fields.put(column.getName(), Field.create(type));
         });
         eventRecord.set(Field.create(fields));
      }

      return eventRecord;
   }

   protected static enum HeaderLabels {
      ACTION("action"),
      ORIGIN("origin"),
      CHANGE("change"),
      SCHEMA("schema"),
      TABLE("table"),
      OBJECT("object"),
      TIME("time");

      private String label;
      public static final int VERSION = 1;

      private HeaderLabels(String label) {
         this.label = label;
      }

      // $FF: synthetic method
      private static HeaderLabels[] $values() {
         return new HeaderLabels[]{ACTION, ORIGIN, CHANGE, SCHEMA, TABLE, OBJECT, TIME};
      }
   }
}
