package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresCDCExtendedRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordBuilderSettings;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation.PostgresSQLOperationCode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BulkOperationRecordsBuilder extends RecordsBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(BulkOperationRecordsBuilder.class);

   public BulkOperationRecordsBuilder(RecordBuilderSettings settings) {
      super(settings);
   }

    public BulkOperationRecordsBuilder() {
        super(null);
    }

    public List createRecords(WalRecord walTransactionRecord) {
      ArrayList sdcExtendedOperationRecordList;
      if (walTransactionRecord == null) {
         LOG.debug("Received CDC null record. Ignoring...");
         sdcExtendedOperationRecordList = null;
      } else {
         Record sdcTransactionRecord = this.createTransactionRecord(walTransactionRecord);
         sdcExtendedOperationRecordList = new ArrayList();
         if (sdcTransactionRecord != null) {
            List sdcOperationList = sdcTransactionRecord.get("/change").getValueAsList();
            if (!sdcOperationList.isEmpty()) {
               int position = 0;
               Iterator var6 = sdcOperationList.iterator();

               while(var6.hasNext()) {
                  Field operation = (Field)var6.next();
                  Record sdcOperationRecord = this.createOperationRecord(walTransactionRecord, operation, position);
                  sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(sdcOperationRecord, walTransactionRecord.getLsn(), walTransactionRecord.getNextLSN()));
               }
            } else {
               sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(null, walTransactionRecord.getLsn(), walTransactionRecord.getNextLSN()));
            }
         } else {
            sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(null, walTransactionRecord.getLsn(), walTransactionRecord.getNextLSN()));
         }
      }

      return sdcExtendedOperationRecordList;
   }

   protected Record createOperationRecord(WalRecord transaction, Field operation, int position) {
      return this.createOperationRecord(transaction, operation, position, operation.getValueAsMap());
   }

   protected Record createOperationHeaders(WalRecord transaction, Field operation, Record record) {
      String kind = WalRecord.getTypeFromChangeMap(operation.getValueAsMap()).toUpperCase();
      record.getHeader().setAttribute("postgres.cdc.schema", WalRecord.getSchemaFromChangeMap(operation.getValueAsMap()));
      record.getHeader().setAttribute("postgres.cdc.table", WalRecord.getTableFromChangeMap(operation.getValueAsMap()));
      record.getHeader().setAttribute("postgres.cdc.operation", kind);
      record.getHeader().setAttribute("sdc.operation.type", String.valueOf(PostgresSQLOperationCode.fromWalVersionOneToCode(kind)));
      this.createMetaDataHeaders(transaction, operation, record);
      return record;
   }

   protected String generateOperationRecordId(WalRecord transaction, Field operation, int position) {
      return String.format("%s - %s - %d", transaction.getXid(), transaction.getLsnAsString(), position);
   }
}
