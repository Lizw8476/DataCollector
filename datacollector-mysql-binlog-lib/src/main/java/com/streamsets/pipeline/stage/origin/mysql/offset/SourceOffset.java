package com.streamsets.pipeline.stage.origin.mysql.offset;

import com.github.shyiko.mysql.binlog.BinaryLogClient;

public interface SourceOffset {
   String format();

   void positionClient(BinaryLogClient var1);
}
