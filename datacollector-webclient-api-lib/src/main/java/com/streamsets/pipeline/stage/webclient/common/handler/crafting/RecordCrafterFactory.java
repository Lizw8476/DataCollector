package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;

public class RecordCrafterFactory {
   private RecordCrafterFactory() {
   }

   public static RecordCrafter build(WebClientRealm realm) {
      return (RecordCrafter)(realm.getSource().equals(WebClientStageSource.Processor) ? (realm.getConfiguration().response().paginationMode().equals(PaginationModeValues.None) ? new InputtedRecordCrafter(realm) : new RecordCrafter(realm)) : new RecordCrafter(realm));
   }
}
