package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.List;
import java.util.Optional;

public class SingleRecordProcessor extends RecordProcessor {
   public SingleRecordProcessor(WebClientRealm realm) {
      super(realm);
   }

   long process(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      this.transferHeaders(outputRecord, headers);
      this.getRealm().getBatchOrchestrator().writeBatch(outputRecord);
      return 1L;
   }

   long process(Optional inputRecord, List outputRecords, WebClientHeaders headers) {
      outputRecords.forEach((outputRecord) -> {
         this.process(Optional.empty(), outputRecord, headers);
      });
      return (long)outputRecords.size();
   }
}
