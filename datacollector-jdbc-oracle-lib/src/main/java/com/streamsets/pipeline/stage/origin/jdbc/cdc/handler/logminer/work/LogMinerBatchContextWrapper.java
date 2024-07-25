package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.BatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.RecordDescriptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContentIdentifier;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageLogMiner;

public class LogMinerBatchContextWrapper extends BatchContextWrapper {
   public LogMinerBatchContextWrapper(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public boolean addRecord(WriterMessageLogMiner message, RecordDescriptor descriptor) {
      boolean added = false;
      if (this.realm.duplicateRecordsInBatchIssueHandling()) {
         if (DatabaseOperation.cud(message.getData().getLogMinerRecord().getRow().getOperationCode())) {
            LogMinerContentIdentifier identifier = message.getData().getLogMinerRecord().getRow().toLogMinerContentIdentifier();
            if (this.identifierSet.contains(identifier)) {
               if (LogVault.isDebugEnabled()) {
                  LogVault.debug("Dropping record from batch as it was already added to this batch previously: {} - {} - {}", message.toString(), descriptor.toString(), identifier.toString());
               }
            } else {
               this.addRecord(descriptor.getRecord(), new String[0]);
               added = true;
            }
         } else {
            this.addRecord(descriptor.getRecord(), new String[0]);
            added = true;
         }
      } else {
         this.addRecord(descriptor.getRecord(), new String[0]);
         added = true;
      }

      return added;
   }
}
