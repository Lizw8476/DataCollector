package com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2SourceOffsetError;
import java.util.Map;

public class Bulk2SourceOffsetHandlerVersion2 implements OffsetHandler {
   public Bulk2SourceOffsetVersion2 upgrade(Bulk2SourceOffsetVersion1 sourceOffsetEntity, Map mappingParameters) {
      return (new Bulk2SourceOffsetVersion2()).setInitialOffset(sourceOffsetEntity.getOffset());
   }

   public Bulk2SourceOffsetVersion2 deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      throw new OffsetException(new StageException(Bulk2SourceOffsetError.BULK2_SOURCE_OFFSET_00, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
   }
}
