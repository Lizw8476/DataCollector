package com.streamsets.pipeline.stage.origin.mysql;

import com.streamsets.pipeline.api.Record;

public interface RecordFactory {
   Record create(String var1);
}
