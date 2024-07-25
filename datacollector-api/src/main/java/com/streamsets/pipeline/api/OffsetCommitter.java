package com.streamsets.pipeline.api;

public interface OffsetCommitter {
   void commit(String var1) throws StageException;
}
