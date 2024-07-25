package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.event.DeleteRowsEventData;
import com.github.shyiko.mysql.binlog.event.EventHeader;
import com.github.shyiko.mysql.binlog.event.EventType;
import com.github.shyiko.mysql.binlog.event.UpdateRowsEventData;
import com.github.shyiko.mysql.binlog.event.WriteRowsEventData;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.gtid.BinLogGtidSourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.position.BinLogPositionSourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.schema.Column;
import com.streamsets.pipeline.stage.origin.mysql.schema.ColumnValue;
import com.streamsets.pipeline.stage.origin.mysql.schema.Table;
import com.streamsets.pipeline.stage.origin.mysql.schema.TableImpl;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class RecordConverter {
   static final String TYPE_FIELD = "Type";
   static final String DATABASE_FIELD = "Database";
   static final String TABLE_FIELD = "Table";
   static final String BIN_LOG_FILENAME_FIELD = "BinLogFilename";
   static final String BIN_LOG_POSITION_FIELD = "BinLogPosition";
   static final String GTID_FIELD = "GTID";
   static final String EVENT_SEQ_NO_FIELD = "SeqNo";
   static final String OFFSET_FIELD = "Offset";
   static final String SERVER_ID_FIELD = "ServerId";
   static final String TIMESTAMP_ID_FIELD = "Timestamp";
   static final String DATA_FIELD = "Data";
   static final String OLD_DATA_FIELD = "OldData";
   private final RecordFactory recordFactory;

   public RecordConverter(RecordFactory recordFactory) {
      this.recordFactory = recordFactory;
   }

   public List toRecords(EnrichedEvent event) {
      EventType eventType = event.getEvent().getHeader().getEventType();
      switch (eventType) {
         case PRE_GA_WRITE_ROWS:
         case WRITE_ROWS:
         case EXT_WRITE_ROWS:
            return this.toRecords(event.getTable(), event.getEvent().getHeader(), (WriteRowsEventData)event.getEvent().getData(), event.getOffset());
         case PRE_GA_UPDATE_ROWS:
         case UPDATE_ROWS:
         case EXT_UPDATE_ROWS:
            return this.toRecords(event.getTable(), event.getEvent().getHeader(), (UpdateRowsEventData)event.getEvent().getData(), event.getOffset());
         case PRE_GA_DELETE_ROWS:
         case DELETE_ROWS:
         case EXT_DELETE_ROWS:
            return this.toRecords(event.getTable(), event.getEvent().getHeader(), (DeleteRowsEventData)event.getEvent().getData(), event.getOffset());
         default:
            throw new IllegalArgumentException(String.format("EventType '%s' not supported", eventType));
      }
   }

   private List toRecords(Table table, EventHeader eventHeader, UpdateRowsEventData eventData, SourceOffset offset) {
      List res = new ArrayList(eventData.getRows().size());
      Iterator var6 = eventData.getRows().iterator();

      while(var6.hasNext()) {
         Map.Entry row = (Map.Entry)var6.next();
         Record record = this.recordFactory.create(offset.format());
         Map fields = this.createHeader(table, eventHeader, offset);
         fields.put("Type", Field.create("UPDATE"));
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(3));
         List columnValuesOld = this.zipColumnsValues(eventData.getIncludedColumnsBeforeUpdate(), table, (Serializable[])row.getKey());
         Map oldData = this.toMap(columnValuesOld);
         fields.put("OldData", Field.create(oldData));
         List columnValues = this.zipColumnsValues(eventData.getIncludedColumns(), table, (Serializable[])row.getValue());
         Map data = this.toMap(columnValues);
         fields.put("Data", Field.create(data));
         if (table instanceof TableImpl) {
            this.generatePrimaryKeyValues(columnValuesOld, columnValues, record);
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), ((TableImpl)table).getPrimaryKeyMetaData().getPrimaryKeyJson());
         }

         record.set(Field.create(fields));
         res.add(record);
      }

      return res;
   }

   private List toRecords(Table table, EventHeader eventHeader, WriteRowsEventData eventData, SourceOffset offset) {
      List res = new ArrayList(eventData.getRows().size());
      Iterator var6 = eventData.getRows().iterator();

      while(var6.hasNext()) {
         Serializable[] row = (Serializable[])var6.next();
         Record record = this.recordFactory.create(offset.format());
         Map fields = this.createHeader(table, eventHeader, offset);
         fields.put("Type", Field.create("INSERT"));
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(1));
         List columnValues = this.zipColumnsValues(eventData.getIncludedColumns(), table, row);
         Map data = this.toMap(columnValues);
         fields.put("Data", Field.create(data));
         if (table instanceof TableImpl) {
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), ((TableImpl)table).getPrimaryKeyMetaData().getPrimaryKeyJson());
         }

         record.set(Field.create(fields));
         res.add(record);
      }

      return res;
   }

   private List toRecords(Table table, EventHeader eventHeader, DeleteRowsEventData eventData, SourceOffset offset) {
      List res = new ArrayList(eventData.getRows().size());
      Iterator var6 = eventData.getRows().iterator();

      while(var6.hasNext()) {
         Serializable[] row = (Serializable[])var6.next();
         Record record = this.recordFactory.create(offset.format());
         Map fields = this.createHeader(table, eventHeader, offset);
         fields.put("Type", Field.create("DELETE"));
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(2));
         List columnValues = this.zipColumnsValues(eventData.getIncludedColumns(), table, row);
         Map data = this.toMap(columnValues);
         fields.put("OldData", Field.create(data));
         if (table instanceof TableImpl) {
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), ((TableImpl)table).getPrimaryKeyMetaData().getPrimaryKeyJson());
         }

         record.set(Field.create(fields));
         res.add(record);
      }

      return res;
   }

   private Map createHeader(Table table, EventHeader header, SourceOffset offset) {
      Map map = new HashMap();
      map.put("Database", Field.create(table.getDatabase()));
      map.put("Table", Field.create(table.getName()));
      map.put("Offset", Field.create(offset.format()));
      map.put("ServerId", Field.create(header.getServerId()));
      map.put("Timestamp", Field.create(header.getTimestamp()));
      if (offset instanceof BinLogPositionSourceOffset) {
         BinLogPositionSourceOffset bo = (BinLogPositionSourceOffset)offset;
         map.put("BinLogFilename", Field.create(bo.getFilename()));
         map.put("BinLogPosition", Field.create(bo.getPosition()));
      } else if (offset instanceof BinLogGtidSourceOffset) {
         BinLogGtidSourceOffset go = (BinLogGtidSourceOffset)offset;
         map.put("GTID", Field.create(go.getGtid()));
         map.put("SeqNo", Field.create(go.getSeqNo()));
      }

      return map;
   }

   private Map toMap(List columnValues) {
      Map data = new HashMap(columnValues.size());
      Iterator var3 = columnValues.iterator();

      while(var3.hasNext()) {
         ColumnValue cv = (ColumnValue)var3.next();
         String name = cv.getHeader().getName();
         Field value = cv.getHeader().getType().toField(cv.getValue());
         data.put(name, value);
      }

      return data;
   }

   private List zipColumnsValues(BitSet columns, Table table, Serializable[] values) {
      List res = new ArrayList(columns.size());
      int n = 0;

      for(int i = 0; i < columns.size(); ++i) {
         if (columns.get(i)) {
            Column col = table.getColumn(i);
            res.add(new ColumnValue(col, values[n]));
            ++n;
         }
      }

      return res;
   }

   private void generatePrimaryKeyValues(List columnValuesOld, List columnValues, Record record) {
      Iterator var4 = columnValuesOld.iterator();

      ColumnValue columnValue;
      while(var4.hasNext()) {
         columnValue = (ColumnValue)var4.next();
         if (columnValue.getHeader().isPrimaryKey()) {
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(columnValue.getHeader().getName()), columnValue.getHeader().getType().toField(columnValue.getValue()).getValueAsString());
         }
      }

      var4 = columnValues.iterator();

      while(var4.hasNext()) {
         columnValue = (ColumnValue)var4.next();
         if (columnValue.getHeader().isPrimaryKey()) {
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get(columnValue.getHeader().getName()), columnValue.getHeader().getType().toField(columnValue.getValue()).getValueAsString());
         }
      }

   }
}
