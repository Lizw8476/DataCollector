package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.LogSequenceNumberWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresCDCExtendedRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PrimaryKeyStatus;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordBuilderSettings;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation.PostgresSQLOperationCode;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation.WalVersionTwoCode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OperationRecordsBuilder extends RecordsBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(OperationRecordsBuilder.class);
   private boolean passesStart = false;
   private String transactionId = null;
   private LogSequenceNumberWrapper logSequenceNumber = null;
   private String timeStamp = null;
   private String nextLogSequenceNumber = null;
   private int position;

   public OperationRecordsBuilder(RecordBuilderSettings settings) {
      super(settings);
   }

    public OperationRecordsBuilder() {
        super(null);
    }

    public List createRecords(WalRecord walOperationRow) {
      List sdcExtendedOperationRecordList = null;
      if (walOperationRow == null) {
         LOG.debug("Received CDC null record. Ignoring...");
         this.passesStart = false;
         this.transactionId = null;
         this.logSequenceNumber = null;
         this.timeStamp = null;
         this.position = -1;
      } else {
         WalVersionTwoCode operationType = PostgresSQLOperationCode.fromWalVersionTwoToEnum(((Field)walOperationRow.getField().getValueAsMap().get("action")).getValueAsString());
         switch (operationType) {
            case BEGIN:
               sdcExtendedOperationRecordList = new ArrayList();
               this.passesStart = this.filter.passesStartValueFilter(walOperationRow.getTimestamp());
               this.transactionId = walOperationRow.getXid();
               this.logSequenceNumber = walOperationRow.getLsn();
               this.timeStamp = walOperationRow.getTimestamp();
               this.nextLogSequenceNumber = walOperationRow.getNextLSN();
               this.position = -1;
               sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(null, this.logSequenceNumber, this.nextLogSequenceNumber));
               break;
            case INSERT:
            case DELETE:
            case UPDATE:
               if (this.passesStart && this.filter.passesOperationFilter(operationType.walName)) {
                  ++this.position;
                  sdcExtendedOperationRecordList = new ArrayList();
                  Record sdcOperationRecord = this.createOperationRecord(walOperationRow, walOperationRow.getField(), this.position);
                  sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(sdcOperationRecord, walOperationRow.getLsn(), this.nextLogSequenceNumber));
               }
               break;
            case COMMIT:
               this.passesStart = false;
               this.transactionId = null;
               this.logSequenceNumber = walOperationRow.getLsn();
               this.timeStamp = null;
               this.nextLogSequenceNumber = null;
               this.position = -1;
         }
      }

      return sdcExtendedOperationRecordList;
   }

   protected Record createOperationRecord(WalRecord row, Field operation, int position) {
      Map rowValues = row.getField().getValueAsMap();
      Record operationRecord = this.context.createRecord(this.generateOperationRecordId(row, operation, position));
      Map operationRecordFields = new HashMap();
      String type = ((Field)rowValues.get("action")).getValueAsString().toUpperCase();
      Set primaryKeys = new HashSet();
      List columns;
      Iterator var10;
      Field value;
      if (type.equals(WalVersionTwoCode.DELETE.getWalCode()) || type.equals(WalVersionTwoCode.UPDATE.getWalCode())) {
         columns = ((Field)rowValues.get("identity")).getValueAsList();
         if (columns != null) {
            var10 = columns.iterator();

            while(var10.hasNext()) {
               value = (Field)var10.next();
               this.createOperationRecordField(type.equals(WalVersionTwoCode.UPDATE.getWalCode()) ? PrimaryKeyStatus.OLD : null, value, operationRecordFields, operationRecord, primaryKeys);
            }
         }
      }

      if (type.equals(WalVersionTwoCode.INSERT.getWalCode()) || type.equals(WalVersionTwoCode.UPDATE.getWalCode())) {
         columns = ((Field)rowValues.get("columns")).getValueAsList();
         var10 = columns.iterator();

         while(var10.hasNext()) {
            value = (Field)var10.next();
            this.createOperationRecordField(type.equals(WalVersionTwoCode.UPDATE.getWalCode()) ? PrimaryKeyStatus.NEW : null, value, operationRecordFields, operationRecord, primaryKeys);
         }
      }

      operationRecord.set(Field.create(operationRecordFields));
      this.createTransactionHeaders(row, operationRecord);
      this.createOperationHeaders(row, operation, operationRecord);
      return operationRecord;
   }

   private void createOperationRecordField(PrimaryKeyStatus status, Field value, Map operationRecordFields, Record record, Set primaryKeys) {
      Map column = value.getValueAsMap();
      Field columnName = (Field)column.get("name");
      Field columnType = (Field)column.get("type");
      Field columnValue = (Field)column.get("value");
      Field field = this.transformOperationRecord(columnType, columnValue);
      if (field != null) {
         operationRecordFields.put(columnName.getValueAsString(), field);
      }

      if (status != null) {
         switch (status) {
            case OLD:
               record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(columnName.getValueAsString()), field.getValueAsString());
               primaryKeys.add(columnName.getValueAsString());
               break;
            case NEW:
               if (primaryKeys.contains(columnName.getValueAsString())) {
                  record.getHeader().setAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get(columnName.getValueAsString()), field.getValueAsString());
               }
         }
      }

   }

   protected Record createTransactionHeaders(WalRecord wal, Record record) {
      record.getHeader().setAttribute("postgres.cdc.xid", this.transactionId);
      record.getHeader().setAttribute("postgres.cdc.lsn", this.logSequenceNumber.getAsString());
      record.getHeader().setAttribute("postgres.cdc.timestamp", this.timeStamp);
      return record;
   }

   protected Record createOperationHeaders(WalRecord wal, Field operation, Record record) {
      Map rowValues = wal.getField().getValueAsMap();
      String type = ((Field)rowValues.get("action")).getValueAsString().toUpperCase();
      record.getHeader().setAttribute("postgres.cdc.schema", ((Field)rowValues.get("schema")).getValueAsString());
      record.getHeader().setAttribute("postgres.cdc.table", ((Field)rowValues.get("table")).getValueAsString());
      record.getHeader().setAttribute("postgres.cdc.operation", type);
      record.getHeader().setAttribute("sdc.operation.type", String.valueOf(PostgresSQLOperationCode.fromWalVersionTwoToCode(type)));
      this.createMetaDataHeaders(wal, operation, record);
      return record;
   }

   protected String generateOperationRecordId(WalRecord chunk, Field operation, int position) {
      return String.format("%s - %s - %d", this.transactionId, this.logSequenceNumber.getAsString(), position);
   }
}
