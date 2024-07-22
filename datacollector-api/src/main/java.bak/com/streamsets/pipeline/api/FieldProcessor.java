package com.streamsets.pipeline.api;

public interface FieldProcessor {
   void process(FieldBatch var1) throws StageException;
}
