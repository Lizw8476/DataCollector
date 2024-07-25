package com.streamsets.service.generator;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.service.lib.Errors;
import java.util.List;

public class GeneratorUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      switch (context.getFromVersion()) {
         case -1:
         case 1:
            return configs;
         case 0:
         default:
            throw new StageException(Errors.DATAFORMAT_0001, new Object[]{context.getFromVersion()});
      }
   }
}
