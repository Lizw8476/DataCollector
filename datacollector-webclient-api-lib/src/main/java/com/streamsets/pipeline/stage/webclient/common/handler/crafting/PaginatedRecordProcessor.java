package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationMode;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.work.WebClientTwoStepWork;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PaginatedRecordProcessor extends RecordProcessor {
   private static final Logger logger = LoggerFactory.getLogger(WebClientTwoStepWork.class);
   private final RecordProcessor postProcessor;
   private boolean firstRecord;

   public PaginatedRecordProcessor(WebClientRealm realm) {
      this(realm, new SingleRecordProcessor(realm));
   }

   public PaginatedRecordProcessor(WebClientRealm realm, RecordProcessor postProcessor) {
      super(realm);
      this.postProcessor = postProcessor;
      this.firstRecord = true;
   }

   long process(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      this.getRealm().getPaginatorProvider().get(inputRecord).paginateLinkInBody(outputRecord);
      List subRecords = this.extractRecords(inputRecord, outputRecord, headers);
      subRecords.forEach((r) -> {
         this.postProcessor.processRecord(inputRecord, r, headers, false);
      });
      return (long)subRecords.size();
   }

   long process(Optional inputRecord, List outputRecords, WebClientHeaders headers) {
      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0062, new Object[0]);
   }

   private List extractRecords(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      return this.extractRecords(inputRecord, outputRecord, headers, this.getRealm().getConfiguration().response().resultFieldPath());
   }

   private List extractRecords(Optional inputRecord, Record outputRecord, WebClientHeaders headers, String resultFieldPath) {
      if (!resultFieldPath.equals("/") && outputRecord.get().getType().equals(Type.LIST) && this.getRealm().getSource().equals(WebClientStageSource.Processor)) {
         return this.extractRecordsFromList(inputRecord, outputRecord, headers);
      } else if (!outputRecord.has(resultFieldPath)) {
         if (this.firstRecord) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0045, new Object[]{this.getRealm().getConfiguration().response().resultFieldPath, outputRecord});
         } else {
            logger.debug("Ignoring record {} due to it missing the result field path.", outputRecord);
            return new ArrayList();
         }
      } else {
         if (this.firstRecord) {
            this.firstRecord = false;
         }

         Field resultField = outputRecord.get(resultFieldPath);
         if (!resultField.getType().equals(Type.LIST)) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0049, new Object[]{resultField.getType(), outputRecord});
         } else {
            List recordsAsFields = resultField.getValueAsList();
            if (recordsAsFields.isEmpty() && this.getRealm().getConfiguration().response().paginationMode().getMode() == PaginationMode.INCREMENTAL) {
               this.getRealm().getPaginatorProvider().get(inputRecord).stop();
            }

            List records = new ArrayList(recordsAsFields.size());

            Record record;
            for(Iterator var8 = recordsAsFields.iterator(); var8.hasNext(); records.add(record)) {
               Field recordAsField = (Field)var8.next();
               if (this.getRealm().getConfiguration().response().keepAllFields()) {
                  record = this.getRealm().getBatchOrchestrator().cloneRecord(outputRecord, Long.toString(this.ordinal.incrementAndGet()));
                  record.set(this.getRealm().getConfiguration().response().resultFieldPath(), recordAsField);
               } else {
                  record = this.getRealm().getContext().createRecord(Long.toString(this.ordinal.incrementAndGet()));
                  record.set(recordAsField);
               }
            }

            return records;
         }
      }
   }

   private List extractRecordsFromList(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      List subRecords = this.extractRecords(inputRecord, outputRecord, headers, "/");
      List flattenedRecords = new ArrayList();
      Iterator var6 = subRecords.iterator();

      while(var6.hasNext()) {
         Record subRecord = (Record)var6.next();
         flattenedRecords.addAll(this.extractRecords(inputRecord, subRecord, headers));
      }

      return flattenedRecords;
   }
}
