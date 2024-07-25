package com.streamsets.pipeline.lib.datawarehouse.sql.table.store;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import java.util.List;

public interface TableDefStore {
   String getDatabase();

   String getSchema();

   TableDef get(String var1) throws StageException;

   void createTable(TableDef var1);

   TableDef addColumns(TableDef var1, List var2, List var3, Record var4) throws StageException;
}
