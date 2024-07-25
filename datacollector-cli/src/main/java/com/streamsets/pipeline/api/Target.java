package com.streamsets.pipeline.api;

public interface Target extends Stage {
   void write(Batch var1) throws StageException;

   public interface Context extends Stage.Context, ToErrorContext, ToEventContext, ToSourceResponseContext, ProcessedContext {
   }
}
