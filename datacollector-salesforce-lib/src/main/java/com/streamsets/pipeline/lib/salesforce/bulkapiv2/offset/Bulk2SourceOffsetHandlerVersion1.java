package com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset;

import com.streamsets.pipeline.lib.offset.OffsetHandler;
import java.util.Map;

public class Bulk2SourceOffsetHandlerVersion1 implements OffsetHandler {
   public Bulk2SourceOffsetVersion1 upgrade(Bulk2SourceOffsetVersion1 sourceOffsetEntity, Map mappingParameters) {
      return sourceOffsetEntity;
   }

   public Bulk2SourceOffsetVersion1 deserializeLegacy(String offsetString, Map mappingParameters) {
      Bulk2SourceOffsetVersion1 offsetEntity = new Bulk2SourceOffsetVersion1();
      offsetEntity.setOffset(offsetString);
      return offsetEntity;
   }

   public String serializeLegacy(Bulk2SourceOffsetVersion1 offsetEntity, Map mappingParameters) {
      return offsetEntity.getOffset();
   }
}
