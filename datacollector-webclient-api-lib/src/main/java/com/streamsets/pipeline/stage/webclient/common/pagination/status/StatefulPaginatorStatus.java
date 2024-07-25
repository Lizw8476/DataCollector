package com.streamsets.pipeline.stage.webclient.common.pagination.status;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.crafting.InputtedRecordCrafter;
import com.streamsets.pipeline.stage.webclient.common.handler.crafting.InputtedSingleRecordProcessor;
import com.streamsets.pipeline.stage.webclient.common.handler.crafting.RecordProcessor;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.HashMap;
import java.util.Optional;

public class StatefulPaginatorStatus extends PaginatorStatus {
   public StatefulPaginatorStatus(WebClientRealm realm) {
      super(realm);
   }

   public void flush() {
      RecordProcessor recordProcessor = new InputtedSingleRecordProcessor(this.getRealm());
      InputtedRecordCrafter recordCrafter = new InputtedRecordCrafter(this.getRealm(), recordProcessor);
      recordCrafter.generate(Optional.ofNullable(this.getInputRecord()), this.getOutputRecords(), new WebClientHeaders(new HashMap()));
   }
}
