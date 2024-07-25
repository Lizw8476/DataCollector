package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InputtedSingleRecordProcessor extends SingleRecordProcessor {
   public InputtedSingleRecordProcessor(WebClientRealm realm) {
      super(realm);
   }

   long process(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      this.transferHeaders((Record)inputRecord.get(), headers);
      ((Record)inputRecord.get()).set(this.getRealm().getConfiguration().output().outputField(), outputRecord.get(), true);
      this.getRealm().getBatchOrchestrator().writeBatch((Record)inputRecord.get());
      return 1L;
   }

   long process(Optional inputRecord, List outputRecords, WebClientHeaders headers) {
      this.transferHeaders((Record)inputRecord.get(), headers);
      List outputFields = new ArrayList(outputRecords.size());
      outputRecords.forEach((outputRecord) -> {
         outputFields.add(outputRecord.get());
      });
      ((Record)inputRecord.get()).set(this.getRealm().getConfiguration().output().outputField(), Field.create(outputFields), true);
      this.getRealm().getBatchOrchestrator().writeBatch((Record)inputRecord.get());
      return (long)outputRecords.size();
   }
}
