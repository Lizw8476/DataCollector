package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.DatabaseTable;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresWalRecordTransformer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation.WalVersionOneCode;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation.WalVersionTwoCode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class RecordsBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(RecordsBuilder.class);
   protected final Source.Context context;
   protected final WalRecordFilter filter;
   protected final PostgresWalRecordTransformer transformer;
   protected final PrimaryKeyWarehouse primaryKeyWarehouse;
   protected final WalVersionOneCode[] walVersionOneCode = WalVersionOneCode.values();
   protected final WalVersionTwoCode[] walVersionTwoCode = WalVersionTwoCode.values();

   public RecordsBuilder() {
      this.context = null;
      this.filter = null;
      this.transformer = null;
      this.primaryKeyWarehouse = null;
   }
   public RecordsBuilder(RecordBuilderSettings settings) {
      this.context = settings.getContext();
      this.filter = settings.getFilter();
      this.transformer = settings.getTransformer();
      this.primaryKeyWarehouse = settings.getPrimaryKeyWarehouse();
   }

   protected Record transformTransactionRecord(Record record) {
      if (this.transformer != null && record != null) {
         this.transformer.transformTransaction(record);
      }

      return record;
   }

   protected Field transformOperationRecord(Field fieldType, Field oldField) {
      Field newField = null;
      if (PostgresWalRecordTransformer.isTransformable(fieldType.getValueAsString())) {
         if (this.transformer != null) {
            newField = this.transformer.transformOperation(fieldType, oldField);
         } else {
            newField = oldField;
         }
      } else {
         newField = PostgresSQLColumnTypes.convertToField(fieldType.getValueAsString(), oldField);
      }

      return newField;
   }

   protected Record createTransactionRecord(WalRecord wal) {
      WalRecord walRecord = this.filter.filterRecord(wal);
      Record record;
      if (walRecord == null) {
         LOG.debug("Received CDC record with LSN {} from stream value filtered out", wal.getLsn().getAsString());
         record = null;
      } else {
         record = this.context.createRecord(((Field)walRecord.getField().getValueAsMap().get("xid")).getValueAsString());
         this.createTransactionHeaders(walRecord, record);
         record.set(walRecord.getField());
      }

      return record;
   }

   protected Record createTransactionHeaders(WalRecord wal, Record record) {
      record.getHeader().setAttribute("postgres.cdc.xid", wal.getXid());
      record.getHeader().setAttribute("postgres.cdc.lsn", wal.getLsnAsString());
      record.getHeader().setAttribute("postgres.cdc.timestamp", wal.getTimestamp());
      return record;
   }

   protected Record createOperationRecord(WalRecord chunk, Field operation, int position, Map values) {
      Record operationRecord = this.context.createRecord(this.generateOperationRecordId(chunk, operation, position));
      Map operationRecordFields = new HashMap();
      String kind = ((Field)values.get("kind")).getValueAsString().toUpperCase();
      Set primaryKeys = new HashSet();
      List columnNames;
      List columnValues;
      if (kind.equals(WalVersionOneCode.DELETE.getWalCode()) || kind.equals(WalVersionOneCode.UPDATE.getWalCode())) {
         Map oldkeys = ((Field)values.get("oldkeys")).getValueAsMap();
         if (oldkeys != null) {
            columnNames = ((Field)oldkeys.get("keynames")).getValueAsList();
            columnValues = ((Field)oldkeys.get("keytypes")).getValueAsList();
            columnValues = ((Field)oldkeys.get("keyvalues")).getValueAsList();

            for(int i = 0; i < columnNames.size(); ++i) {
               Field field = this.transformOperationRecord((Field)columnValues.get(i), (Field)columnValues.get(i));
               if (field != null) {
                  if (kind.equals(WalVersionOneCode.DELETE.getWalCode())) {
                     operationRecordFields.put(((Field)columnNames.get(i)).getValueAsString(), field);
                  } else {
                     this.createPrimaryKeyHeader(PrimaryKeyStatus.OLD, ((Field)columnNames.get(i)).getValueAsString(), field, operationRecord);
                     primaryKeys.add(((Field)columnNames.get(i)).getValueAsString());
                  }
               }
            }
         }
      }

      if (kind.equals(WalVersionOneCode.INSERT.getWalCode()) || kind.equals(WalVersionOneCode.UPDATE.getWalCode())) {
         columnNames = ((Field)values.get("columnnames")).getValueAsList();
         columnNames = ((Field)values.get("columntypes")).getValueAsList();
         columnValues = ((Field)values.get("columnvalues")).getValueAsList();

         for(int i = 0; i < columnNames.size(); ++i) {
            Field field = this.transformOperationRecord((Field)columnNames.get(i), (Field)columnValues.get(i));
            if (field != null) {
               operationRecordFields.put(((Field)columnNames.get(i)).getValueAsString(), field);
               if (kind.equals(WalVersionOneCode.UPDATE.getWalCode()) && primaryKeys.contains(((Field)columnNames.get(i)).getValueAsString())) {
                  this.createPrimaryKeyHeader(PrimaryKeyStatus.NEW, ((Field)columnNames.get(i)).getValueAsString(), field, operationRecord);
               }
            }
         }
      }

      operationRecord.set(Field.create(operationRecordFields));
      this.createTransactionHeaders(chunk, operationRecord);
      this.createOperationHeaders(chunk, operation, operationRecord);
      return operationRecord;
   }

   protected void createMetaDataHeaders(WalRecord wal, Field operation, Record record) {
      DatabaseTable databaseTable = new DatabaseTable(record.getHeader().getAttribute("postgres.cdc.schema"), record.getHeader().getAttribute("postgres.cdc.table"));
      record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get(), this.primaryKeyWarehouse.getPrimaryKeyMetaData(databaseTable).getPrimaryKeyJson());
   }

   protected void createPrimaryKeyHeader(PrimaryKeyStatus status, String columnName, Field columnValue, Record record) {
      switch (status) {
         case OLD:
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(columnName), columnValue.getValueAsString());
            break;
         case NEW:
            record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get(columnName), columnValue.getValueAsString());
      }

   }

   protected abstract Record createOperationRecord(WalRecord var1, Field var2, int var3);

   protected abstract Record createOperationHeaders(WalRecord var1, Field var2, Record var3);

   protected abstract String generateOperationRecordId(WalRecord var1, Field var2, int var3);

   public abstract List createRecords(WalRecord var1);
}
