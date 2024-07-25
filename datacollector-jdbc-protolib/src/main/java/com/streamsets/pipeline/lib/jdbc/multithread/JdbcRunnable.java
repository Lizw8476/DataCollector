package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.StageException;
import java.sql.ResultSet;
import java.sql.SQLException;

public interface JdbcRunnable {
   void createAndAddRecord(ResultSet var1, TableRuntimeContext var2, BatchContext var3) throws SQLException, StageException;

   boolean generateSchemaChanges(BatchContext var1) throws SQLException;
}
