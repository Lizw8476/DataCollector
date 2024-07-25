package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;

public class RecordProcessorFactory {
   public static RecordProcessor build(WebClientRealm realm) {
      return (RecordProcessor)(realm.getConfiguration().response().paginationMode() == PaginationModeValues.None ? (realm.getSource().equals(WebClientStageSource.Processor) ? new InputtedSingleRecordProcessor(realm) : new SingleRecordProcessor(realm)) : (realm.getSource().equals(WebClientStageSource.Processor) ? new PaginatedRecordProcessor(realm, new InputtedPaginatedRecordProcessor(realm)) : new PaginatedRecordProcessor(realm, new SingleRecordProcessor(realm))));
   }
}
