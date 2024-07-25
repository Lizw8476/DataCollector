package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.StageException;
import java.util.Iterator;
import java.util.List;

public interface JdbcRecordWriter {
   void deinit();

   List writeBatch(Iterator var1) throws StageException;

   List writePerRecord(Iterator var1) throws StageException;
}
