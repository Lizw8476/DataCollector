package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFileWriter;
import java.util.List;

public abstract class StageConfig implements StageConfigs {
   public abstract List init(Target.Context var1, AzureDataWarehouseConfig var2);

   public abstract void destroy();

   public abstract StageFileWriter getStageWriter(DataConfigs var1, StageConfigs var2);
}
