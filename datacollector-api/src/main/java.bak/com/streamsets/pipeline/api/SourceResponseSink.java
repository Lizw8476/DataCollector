package com.streamsets.pipeline.api;

import java.util.List;

public interface SourceResponseSink {
   void addResponse(Record var1);

   List getResponseRecords();
}
