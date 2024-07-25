package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.builder;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.LogSequenceNumberWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresCDCExtendedRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordBuilderSettings;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordsBuilder;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.WalRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.operation.PostgresSQLOperationCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChunkedOperationRecordsBuilder extends RecordsBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(ChunkedOperationRecordsBuilder.class);
   private boolean passesStart = false;
   private String transactionId = null;
   private LogSequenceNumberWrapper logSequenceNumber = null;
   private String timeStamp = null;
   private String nextLogSequenceNumber = null;
   private int position;

   public ChunkedOperationRecordsBuilder(RecordBuilderSettings settings) {
      super(settings);
   }

   public ChunkedOperationRecordsBuilder() {
      super(null);
   }

   public List createRecords(WalRecord walChunkRecord) {
      List sdcExtendedOperationRecordList = null;
      if (walChunkRecord == null) {
         LOG.debug("Received CDC null record. Ignoring...");
         this.passesStart = false;
         this.transactionId = null;
         this.logSequenceNumber = null;
         this.timeStamp = null;
         this.position = 0;
      } else {
         walChunkRecord.getField();
         switch (walChunkRecord.getType()) {
            case TRANSACTION_BEGIN:
               sdcExtendedOperationRecordList = new ArrayList();
               this.passesStart = this.filter.passesStartValueFilter(walChunkRecord.getTimestamp());
               this.transactionId = walChunkRecord.getXid();
               this.logSequenceNumber = walChunkRecord.getLsn();
               this.timeStamp = walChunkRecord.getTimestamp();
               this.nextLogSequenceNumber = walChunkRecord.getNextLSN();
               this.position = 0;
               sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(null, this.logSequenceNumber, this.nextLogSequenceNumber));
               break;
            case OPERATION:
               if (this.passesStart) {
                  sdcExtendedOperationRecordList = new ArrayList();
                  String changeType = ((Field)walChunkRecord.getField().getValueAsMap().get("kind")).getValueAsString();
                  if (this.filter.passesOperationFilter(changeType)) {
                     Record sdcOperationRecord = this.createOperationRecord(walChunkRecord, walChunkRecord.getField(), this.position);
                     sdcExtendedOperationRecordList.add(new PostgresCDCExtendedRecord(sdcOperationRecord, walChunkRecord.getLsn(), this.nextLogSequenceNumber));
                  }
               }
               break;
            case TRANSACTION_END:
               this.passesStart = false;
               this.transactionId = null;
               this.logSequenceNumber = walChunkRecord.getLsn();
               this.timeStamp = null;
               this.nextLogSequenceNumber = null;
               this.position = 0;
         }
      }

      return sdcExtendedOperationRecordList;
   }

   protected Record createOperationRecord(WalRecord chunk, Field operation, int position) {
      return this.createOperationRecord(chunk, operation, position, chunk.getField().getValueAsMap());
   }

   protected Record createTransactionHeaders(WalRecord wal, Record record) {
      record.getHeader().setAttribute("postgres.cdc.xid", this.transactionId);
      record.getHeader().setAttribute("postgres.cdc.lsn", this.logSequenceNumber.getAsString());
      record.getHeader().setAttribute("postgres.cdc.timestamp", this.timeStamp);
      return record;
   }

   protected Record createOperationHeaders(WalRecord wal, Field operation, Record record) {
      Map chunkValues = wal.getField().getValueAsMap();
      String kind = ((Field)chunkValues.get("kind")).getValueAsString().toUpperCase();
      record.getHeader().setAttribute("postgres.cdc.schema", ((Field)chunkValues.get("schema")).getValueAsString());
      record.getHeader().setAttribute("postgres.cdc.table", ((Field)chunkValues.get("table")).getValueAsString());
      record.getHeader().setAttribute("postgres.cdc.operation", kind);
      record.getHeader().setAttribute("sdc.operation.type", String.valueOf(PostgresSQLOperationCode.fromWalVersionOneToCode(kind)));
      this.createMetaDataHeaders(wal, operation, record);
      return record;
   }

   protected String generateOperationRecordId(WalRecord chunk, Field operation, int position) {
      return String.format("%s - %s - %d", this.transactionId, this.logSequenceNumber.getAsString(), position);
   }
}
