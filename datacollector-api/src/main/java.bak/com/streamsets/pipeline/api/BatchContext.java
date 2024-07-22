package com.streamsets.pipeline.api;

import java.util.List;

public interface BatchContext extends ToErrorContext, ToEventContext, ProcessedContext {
   BatchMaker getBatchMaker();

   List getSourceResponseRecords();

   void adjustBatchTime(long var1);
}
