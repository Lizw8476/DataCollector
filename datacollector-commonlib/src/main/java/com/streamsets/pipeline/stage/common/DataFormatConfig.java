package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.config.DataFormat;
import java.util.List;

public interface DataFormatConfig {
   boolean init(ProtoConfigurableEntity.Context var1, DataFormat var2, String var3, String var4, List var5);
}
