package com.streamsets.stage.config.triggers;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.definitions.TableDef;

public interface LoadTrigger {
   LoadedRecordsInformation process(TableDef var1, String var2) throws StageException;
}
