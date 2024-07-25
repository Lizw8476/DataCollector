package com.streamsets.stage.config.utils;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import java.util.List;
import java.util.Set;

public interface DriftGenerator {
   List generateDriftColumns(Target.Context var1, TargetDataConfigs var2, Set var3, Record var4);
}
