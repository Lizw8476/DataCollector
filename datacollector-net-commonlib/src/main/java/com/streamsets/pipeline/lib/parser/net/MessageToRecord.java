package com.streamsets.pipeline.lib.parser.net;

import com.streamsets.pipeline.api.Record;

public interface MessageToRecord {
   void populateRecord(Record var1);
}
