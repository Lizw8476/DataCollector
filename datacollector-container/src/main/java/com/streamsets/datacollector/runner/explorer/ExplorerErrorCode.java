package com.streamsets.datacollector.runner.explorer;

import com.streamsets.pipeline.api.ErrorCode;

public enum ExplorerErrorCode implements ErrorCode {
   EXPLORER_00("ExplorerLoad init error: {}"),
   EXPLORER_01("ExplorerLoad load error: {}"),
   EXPLORER_02("ExplorerLoad destroy error: {}"),
   EXPLORER_03("ExplorerSearch init error: {}"),
   EXPLORER_04("ExplorerSearch load error: {}"),
   EXPLORER_05("ExplorerSearch destroy error: {}"),
   EXPLORER_06("Data not available for search"),
   EXPLORER_07("prepareSearch() not invoked before search"),
   EXPLORER_08("ExplorerSearcher error: {}"),
   EXPLORER_09("Explorer search reached maximum number of concurrent searches for this explorer, wait for their completion"),
   EXPLORER_10("Explorer searcher does not exist");

   private final String msg;

   private ExplorerErrorCode(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static ExplorerErrorCode[] $values() {
      return new ExplorerErrorCode[]{EXPLORER_00, EXPLORER_01, EXPLORER_02, EXPLORER_03, EXPLORER_04, EXPLORER_05, EXPLORER_06, EXPLORER_07, EXPLORER_08, EXPLORER_09, EXPLORER_10};
   }
}
