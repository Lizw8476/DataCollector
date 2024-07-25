package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum OracleFunction {
   HEXTORAW_STRICT(Pattern.compile("HEXTORAW\\('([0-9A-Fa-f]*)'\\)", 2), "HEXTORAW('", "')", OracleCDCOriginError.ORACLE_CDC_1077),
   HEXTORAW(Pattern.compile(".*HEXTORAW\\('([0-9A-Fa-f]*)'\\)", 11), "HEXTORAW('", "')", OracleCDCOriginError.ORACLE_CDC_1077),
   TO_BLOB(Pattern.compile(".*TO_BLOB\\('(.*)'\\)", 11), "TO_BLOB('", "')", OracleCDCOriginError.ORACLE_CDC_1209),
   TO_CLOB(Pattern.compile(".*TO_CLOB\\('(.*)'\\)", 11), "TO_CLOB('", "')", OracleCDCOriginError.ORACLE_CDC_1210),
   CAST_TO_RAW(Pattern.compile(".*UTL_RAW\\.CAST_TO_RAW\\('(.*)'\\)", 11), "UTL_RAW.CAST_TO_RAW('", "')", OracleCDCOriginError.ORACLE_CDC_1211);

   public final Pattern pattern;
   public final String prefix;
   public final String postfix;
   public final OracleCDCOriginError formatError;

   private OracleFunction(Pattern pattern, String prefix, String postfix, OracleCDCOriginError formatError) {
      this.pattern = pattern;
      this.prefix = prefix;
      this.postfix = postfix;
      this.formatError = formatError;
   }

   public Optional extract(String call) {
      Matcher matcher = this.pattern.matcher(call);
      Optional optional;
      if (matcher.matches()) {
         optional = Optional.of(matcher.group(1));
      } else {
         optional = Optional.empty();
      }

      return optional;
   }

   public String insert(String s) {
      return this.prefix + s + this.postfix;
   }

   // $FF: synthetic method
   private static OracleFunction[] $values() {
      return new OracleFunction[]{HEXTORAW_STRICT, HEXTORAW, TO_BLOB, TO_CLOB, CAST_TO_RAW};
   }
}
