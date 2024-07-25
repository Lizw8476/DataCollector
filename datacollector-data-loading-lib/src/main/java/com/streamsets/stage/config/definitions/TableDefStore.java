package com.streamsets.stage.config.definitions;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.utils.DriftDetector;

public interface TableDefStore {
   boolean upperCaseSchema();

   String getDatabase();

   String getSchema();

   TableDef get(String var1) throws StageException;

   TableDef queryDriftChanges(TableDef var1, DriftDetector.DriftResult var2) throws StageException;
}
