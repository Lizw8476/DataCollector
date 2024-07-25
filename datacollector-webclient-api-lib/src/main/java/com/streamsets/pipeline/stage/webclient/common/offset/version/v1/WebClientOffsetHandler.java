package com.streamsets.pipeline.stage.webclient.common.offset.version.v1;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import java.util.Map;

public class WebClientOffsetHandler implements OffsetHandler {
   public WebClientOffset upgrade(WebClientOffset sourceOffsetEntity, Map mappingParameters) {
      return sourceOffsetEntity;
   }

   public WebClientOffset deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      throw new OffsetException(new StageException(WebClientError.WEB_CLIENT_OFFSET_0000, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
   }
}
