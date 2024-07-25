package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class MissingColumnsException extends RuntimeException {
   private final OracleCDCOriginError error;
   private final String statement;
   private final Map columns;

   public MissingColumnsException(OracleCDCOriginError error, String statement, Map columns) {
      this.error = error;
      this.statement = statement;
      this.columns = columns;
   }

   public String getMessage() {
      return Utils.format(this.error.getMessage(), new Object[]{this.error.getCode(), this.statement, StringUtils.join(new Map[]{this.columns})});
   }
}
