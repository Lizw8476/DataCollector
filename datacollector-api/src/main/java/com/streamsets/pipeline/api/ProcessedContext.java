package com.streamsets.pipeline.api;

import java.util.Collection;

public interface ProcessedContext {
   void complete(Record var1);

   void complete(Collection var1);
}
