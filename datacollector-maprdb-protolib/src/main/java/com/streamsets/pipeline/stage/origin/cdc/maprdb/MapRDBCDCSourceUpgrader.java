package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.List;

public class MapRDBCDCSourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      return configs;
   }
}
