package com.streamsets.pipeline.lib.offset;

import java.util.Map;
import org.slf4j.LoggerFactory;

public interface OffsetHandler {
   Offset upgrade(Offset var1, Map var2);

   default Offset deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      LoggerFactory.getLogger(this.getClass()).error(String.format("Legacy deserialization invoked for a non-legacy offset class or a legacy one missing necessary legacy implementations for backwards compatibility: %s", offsetString));
      throw new OffsetException(new UnsupportedOperationException());
   }
}
