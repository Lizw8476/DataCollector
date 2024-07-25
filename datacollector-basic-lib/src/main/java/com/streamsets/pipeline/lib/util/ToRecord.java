package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;

public interface ToRecord {
   Record createRecord(Source.Context var1, String var2, long var3, String var5, boolean var6) throws ToRecordException;
}
