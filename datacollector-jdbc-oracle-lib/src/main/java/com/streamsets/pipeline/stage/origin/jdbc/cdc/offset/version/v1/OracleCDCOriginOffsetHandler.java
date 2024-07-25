package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.version.v1;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import java.util.Map;

public class OracleCDCOriginOffsetHandler implements OffsetHandler {
   public OracleCDCOriginOffset upgrade(OracleCDCOriginOffset sourceOffsetEntity, Map mappingParameters) {
      return sourceOffsetEntity;
   }

   public OracleCDCOriginOffset deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      throw new OffsetException(new StageException(OracleCDCOriginError.ORACLE_CDC_0023, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
   }
}
