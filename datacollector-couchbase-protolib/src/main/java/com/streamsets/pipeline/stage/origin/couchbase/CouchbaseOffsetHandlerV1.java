package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.couchbase.Errors;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import java.util.Map;

public class CouchbaseOffsetHandlerV1 implements OffsetHandler {
   public CouchbaseOffsetV1 upgrade(CouchbaseOffsetV1 sourceOffsetEntity, Map mappingParameters) {
      return sourceOffsetEntity;
   }

   public CouchbaseOffsetV1 deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      throw new OffsetException(new StageException(Errors.COUCHBASE_100, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
   }
}
