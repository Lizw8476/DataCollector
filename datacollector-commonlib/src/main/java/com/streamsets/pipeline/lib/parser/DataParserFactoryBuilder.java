package com.streamsets.pipeline.lib.parser;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.lib.data.DataFactoryBuilder;

public class DataParserFactoryBuilder extends DataFactoryBuilder {
   public DataParserFactoryBuilder(ProtoConfigurableEntity.Context context, DataParserFormat format) {
      super(context, format);
   }

   public DataParserFactory build() {
      return new WrapperDataParserFactory((DataParserFactory)super.build());
   }
}
