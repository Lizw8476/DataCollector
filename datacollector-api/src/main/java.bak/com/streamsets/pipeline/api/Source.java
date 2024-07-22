package com.streamsets.pipeline.api;

public interface Source extends ProtoSource {
   String POLL_SOURCE_OFFSET_KEY = "$com.streamsets.datacollector.pollsource.offset$";

   String produce(String var1, int var2, BatchMaker var3) throws StageException;

   public interface Context extends ProtoSource.Context, ToErrorContext, ToEventContext, ProcessedContext {
   }
}
