package com.streamsets.pipeline.lib.dirspooler.client.offset;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import java.util.Map;

public class SpoolerOffsetHandlerV1 implements OffsetHandler {
   public Offset upgrade(Offset sourceOffsetEntity, Map mappingParameters) {

      return sourceOffsetEntity;
   }

   public SpoolerOffsetV1 deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      throw new OffsetException(new StageException(Errors.SPOOLDIR_100, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
   }
}
