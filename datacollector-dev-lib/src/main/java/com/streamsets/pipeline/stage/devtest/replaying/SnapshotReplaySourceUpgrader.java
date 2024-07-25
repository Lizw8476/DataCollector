package com.streamsets.pipeline.stage.devtest.replaying;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class SnapshotReplaySourceUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
   }
}
