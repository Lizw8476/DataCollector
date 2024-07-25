package com.streamsets.pipeline.lib.datawarehouse.sql;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;

public interface LoadTrigger {
   void process(TableDef var1, String var2) throws StageException;
}
