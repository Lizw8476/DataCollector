package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.SourceResponseSink;
import java.util.ArrayList;
import java.util.List;

public class SourceResponseSinkImpl implements SourceResponseSink {
   private List responseRecords = new ArrayList();

   public void addResponse(Record record) {
      this.responseRecords.add(record);
   }

   public List getResponseRecords() {
      return this.responseRecords;
   }
}
