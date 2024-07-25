package com.streamsets.pipeline.stage.processor.zip;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public final class FieldZipProcessorUpgrader implements StageUpgrader {
   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      switch (fromVersion) {
         case 1:
            return configs;
         default:
            throw new IllegalStateException(Utils.format("Unexpected fromVersion {}", new Object[]{fromVersion}));
      }
   }
}
