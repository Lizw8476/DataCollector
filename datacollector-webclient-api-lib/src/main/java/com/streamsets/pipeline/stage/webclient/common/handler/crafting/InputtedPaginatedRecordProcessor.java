package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.List;
import java.util.Optional;

public class InputtedPaginatedRecordProcessor extends RecordProcessor {
   protected InputtedPaginatedRecordProcessor(WebClientRealm realm) {
      super(realm);
   }

   long process(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      this.getRealm().getPaginatorProvider().get(inputRecord).getStatus().getOutputRecords().add(outputRecord);
      return 0L;
   }

   long process(Optional inputRecord, List outputRecords, WebClientHeaders headers) {
      outputRecords.forEach((outputRecord) -> {
         this.process(inputRecord, outputRecord, headers);
      });
      return 0L;
   }
}
