package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.offset;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetException;
import com.streamsets.pipeline.lib.offset.OffsetHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion.OffsetHelper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCOffsetError;
import java.util.Map;

public class OracleCDCOffsetHandlerVersion2 implements OffsetHandler {
   public Offset upgrade(Offset sourceOffset, Map mappingParameters) {
      OracleCDCOffsetVersion1 sourceOffsetEntity = (OracleCDCOffsetVersion1) sourceOffset;
      return (new OracleCDCOffsetVersion2()).setValid(sourceOffsetEntity.isValid()).setMode(OffsetHelper.versionToMode(sourceOffsetEntity.getVersion())).setTimestamp(sourceOffsetEntity.getTimestamp()).setScn(sourceOffsetEntity.getScn()).setTxnId(sourceOffsetEntity.getTxnId()).setSequence(sourceOffsetEntity.getSequence());
   }

   public OracleCDCOffsetVersion2 deserializeLegacy(String offsetString, Map mappingParameters) throws OffsetException {
      throw new OffsetException(new StageException(OracleCDCOffsetError.ORACLE_CDC_OFFSET_03, new Object[]{offsetString, mappingParameters == null ? null : mappingParameters.toString()}));
   }
}
