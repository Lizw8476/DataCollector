package com.streamsets.pipeline.lib.generator;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.lib.data.DataFactoryBuilder;

public class DataGeneratorFactoryBuilder extends DataFactoryBuilder {
   public DataGeneratorFactoryBuilder(ProtoConfigurableEntity.Context context, DataGeneratorFormat format) {
      super(context, format);
   }
}
