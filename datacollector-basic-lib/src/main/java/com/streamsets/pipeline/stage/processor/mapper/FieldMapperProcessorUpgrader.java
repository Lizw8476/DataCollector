package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.List;

public class FieldMapperProcessorUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      return configs;
   }
}
