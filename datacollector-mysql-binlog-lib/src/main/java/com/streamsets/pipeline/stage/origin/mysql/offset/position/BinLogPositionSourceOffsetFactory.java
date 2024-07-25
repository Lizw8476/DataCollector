package com.streamsets.pipeline.stage.origin.mysql.offset.position;

import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffsetFactory;

public class BinLogPositionSourceOffsetFactory implements SourceOffsetFactory {
   public SourceOffset create(String offset) {
      return BinLogPositionSourceOffset.parse(offset);
   }
}
