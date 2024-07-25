package com.streamsets.pipeline.stage.origin.mysql.offset.gtid;

import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffsetFactory;

public class BinLogGtidSourceOffsetFactory implements SourceOffsetFactory {
   public SourceOffset create(String offset) {
      return BinLogGtidSourceOffset.parse(offset);
   }
}
