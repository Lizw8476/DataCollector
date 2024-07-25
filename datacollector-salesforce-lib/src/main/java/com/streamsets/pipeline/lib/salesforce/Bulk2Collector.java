package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import java.util.Map;
import org.jetbrains.annotations.NotNull;

public interface Bulk2Collector {
   void init();

   boolean isPreview();

   BatchContext startBatch();

   String addRecord(BatchMaker var1, Map var2);

   void endBatch(BatchContext var1);

   boolean isDestroyed();

   boolean incrementalMode();

   String initialOffset();

   String prepareQuery(@NotNull String var1);

   String prepareQuery(@NotNull Record var1);

   String prepareOffsetQuery(@NotNull String var1);

   String preparePartitionQuery(@NotNull String var1, String var2, boolean var3);
}
