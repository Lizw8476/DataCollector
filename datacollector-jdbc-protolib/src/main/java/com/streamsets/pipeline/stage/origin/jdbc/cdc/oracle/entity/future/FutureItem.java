package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.future;

import com.streamsets.pipeline.api.Record;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import org.jetbrains.annotations.Nullable;

public interface FutureItem {
   int getSequence();

   String getSql();

   boolean isGroup();

   Record getRecord() throws ExecutionException, InterruptedException, IOException, ParsingTimeoutException;

   @Nullable FutureGroup join(FutureWrapper var1) throws ExecutionException, InterruptedException, ParsingTimeoutException;
}
