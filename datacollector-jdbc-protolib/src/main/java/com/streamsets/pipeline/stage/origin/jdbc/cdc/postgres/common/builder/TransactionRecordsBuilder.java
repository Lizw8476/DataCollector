package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresCDCExtendedRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordBuilderSettings;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecord;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TransactionRecordsBuilder extends RecordsBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(TransactionRecordsBuilder.class);

   public TransactionRecordsBuilder(RecordBuilderSettings settings) {
      super(settings);
   }

   public List createRecords(WalRecord walTransactionRecord) {
      ArrayList sdcExtendedTransactionRecordList;
      if (walTransactionRecord == null) {
         LOG.debug("Received CDC null record. Ignoring...");
         sdcExtendedTransactionRecordList = null;
      } else {
         Record sdcTransactionRecord = this.createTransactionRecord(walTransactionRecord);
         sdcTransactionRecord = this.transformTransactionRecord(sdcTransactionRecord);
         sdcExtendedTransactionRecordList = new ArrayList();
         sdcExtendedTransactionRecordList.add(new PostgresCDCExtendedRecord(sdcTransactionRecord, walTransactionRecord.getLsn(), walTransactionRecord.getNextLSN()));
      }

      return sdcExtendedTransactionRecordList;
   }

   protected Record createOperationRecord(WalRecord wal, Field operation, int position) {
      return null;
   }

   protected Record createOperationHeaders(WalRecord wal, Field operation, Record record) {
      return null;
   }

   protected String generateOperationRecordId(WalRecord wal, Field operation, int position) {
      return null;
   }
}
