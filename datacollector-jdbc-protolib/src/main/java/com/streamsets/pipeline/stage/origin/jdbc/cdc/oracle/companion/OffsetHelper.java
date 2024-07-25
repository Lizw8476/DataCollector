package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCOffsetError;

public class OffsetHelper {
   public static String versionToMode(String version) {
      String offsetMode;
      if (version == null) {
         offsetMode = null;
      } else {
         switch (version) {
            case "v2":
               offsetMode = "committed";
               break;
            case "v3":
               offsetMode = "uncommitted";
               break;
            default:
               throw new StageException(OracleCDCOffsetError.ORACLE_CDC_OFFSET_00, new Object[]{version});
         }
      }

      return offsetMode;
   }
}
