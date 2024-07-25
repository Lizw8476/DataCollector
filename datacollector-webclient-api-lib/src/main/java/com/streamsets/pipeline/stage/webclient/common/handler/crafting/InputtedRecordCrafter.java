package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Optional;

public class InputtedRecordCrafter extends RecordCrafter {
   public InputtedRecordCrafter(WebClientRealm realm) {
      super(realm);
   }

   public InputtedRecordCrafter(WebClientRealm realm, RecordProcessor processor) {
      super(realm);
      this.processor = processor;
   }

   protected void generate(DataParser parser, Optional inputRecord, WebClientData data, WebClientHeaders headers) throws IOException {
      boolean missingValue = true;
      Record outputRecord;
      switch (this.getRealm().getConfiguration().output().multipleValuesBehavior()) {
         case FIRST_ONLY:
            outputRecord = parser.parse();
            if (outputRecord != null) {
               missingValue = this.isEmpty(outputRecord);
               this.processor.processRecord(inputRecord, outputRecord, headers);
            }
            break;
         case ALL_AS_LIST:
            List outputRecords = new LinkedList();

            while((outputRecord = parser.parse()) != null) {
               missingValue = missingValue && this.isEmpty(outputRecord);
               outputRecords.add(outputRecord);
            }

            this.processor.processRecords(inputRecord, outputRecords, headers);
            break;
         case SPLIT_INTO_MULTIPLE_RECORDS:
            while((outputRecord = parser.parse()) != null) {
               missingValue = missingValue && this.isEmpty(outputRecord);
               Record inputRecordClone = this.getRealm().getBatchOrchestrator().cloneRecord((Record)inputRecord.orElse(null), Long.toString(this.processor.getOrdinal().incrementAndGet()));
               this.processor.processRecord(Optional.ofNullable(inputRecordClone), outputRecord, headers);
            }
      }

      if (missingValue && inputRecord.isPresent() && this.getRealm().getPaginatorProvider().get(inputRecord).getStatus().getOutputRecords().isEmpty()) {
         this.handleMissingValue((Record)inputRecord.get());
      }

   }

   public void generate(Optional inputRecord, List records, WebClientHeaders headers) {
      boolean missingValue = true;
      ListIterator recordIterator = records.listIterator();
      Record outputRecord;
      switch (this.getRealm().getConfiguration().output().multipleValuesBehavior()) {
         case FIRST_ONLY:
            if (recordIterator.hasNext()) {
               outputRecord = (Record)recordIterator.next();
               missingValue = this.isEmpty(outputRecord);
               this.processor.processRecord(inputRecord, outputRecord, headers);
            }
            break;
         case ALL_AS_LIST:
            List outputRecords = new LinkedList();

            while(recordIterator.hasNext()) {
               outputRecord = (Record)recordIterator.next();
               missingValue = missingValue && this.isEmpty(outputRecord);
               outputRecords.add(outputRecord);
            }

            this.processor.processRecords(inputRecord, outputRecords, headers);
            break;
         case SPLIT_INTO_MULTIPLE_RECORDS:
            while(recordIterator.hasNext()) {
               outputRecord = (Record)recordIterator.next();
               missingValue = missingValue && this.isEmpty(outputRecord);
               Record inputRecordClone = this.getRealm().getBatchOrchestrator().cloneRecord((Record)inputRecord.orElse(null), Long.toString(this.processor.getOrdinal().incrementAndGet()));
               this.processor.processRecord(Optional.ofNullable(inputRecordClone), outputRecord, headers);
            }
      }

      if (missingValue && inputRecord.isPresent() && this.getRealm().getPaginatorProvider().get(inputRecord).getStatus().getOutputRecords().isEmpty()) {
         this.handleMissingValue((Record)inputRecord.get());
      }

   }

   public void handleMissingValue(Record inputRecord) {
      switch (this.getRealm().getConfiguration().output().missingValuesBehavior()) {
         case PASS_RECORD_ON:
            this.processor.processRecord(Optional.empty(), inputRecord, new WebClientHeaders(new HashMap()));
            break;
         case SEND_TO_ERROR:
            this.getRealm().getErrorRecordHandler().onError(new OnRecordErrorException(inputRecord, WebClientError.WEB_CLIENT_RUNTIME_0065, new Object[]{inputRecord}));
      }

   }

   public boolean isEmpty(Record record) {
      return this.checkForEmptyList(record) || this.checkForEmptyMap(record);
   }

   public boolean checkForEmptyList(Record record) {
      return record.get().getType().equals(Type.LIST) && record.get().getValueAsList().isEmpty();
   }

   public boolean checkForEmptyMap(Record record) {
      return record.get().getType().equals(Type.MAP) && record.get().getValueAsMap().isEmpty();
   }
}
