package com.streamsets.pipeline.api;

import java.util.List;

public interface Processor extends Stage {
   void process(Batch var1, BatchMaker var2) throws StageException;

   public interface Context extends Stage.Context, ToErrorContext, ToEventContext, ProcessedContext {
      List getOutputLanes();

      Record createRecord(Record var1);

      Record createRecord(Record var1, String var2);

      Record createRecord(Record var1, byte[] var2, String var3);

      /** @deprecated */
      @Deprecated
      Record cloneRecord(Record var1);

      Record cloneRecord(Record var1, String var2);
   }
}
