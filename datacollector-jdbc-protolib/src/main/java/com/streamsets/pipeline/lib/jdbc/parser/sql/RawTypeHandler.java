package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RawTypeHandler {
   private static final Logger LOG = LoggerFactory.getLogger(RawTypeHandler.class);
   private static final Pattern HEX_TO_RAW_PATTERN = Pattern.compile("HEXTORAW\\('(.*)'\\)");

   public static byte[] parseRaw(String column, String value, int columnType) throws StageException {
      if (value == null) {
         return null;
      } else {
         Matcher m = HEX_TO_RAW_PATTERN.matcher(value);
         if (m.find()) {
            try {
               return Hex.decodeHex(m.group(1).toCharArray());
            } catch (DecoderException var5) {
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_204, var5, new Object[]{m.group(1), var5.getMessage()}));
               throw new StageException(JdbcErrors.JDBC_204, new Object[]{m.group(1), var5.getMessage()});
            }
         } else {
            throw new UnsupportedFieldTypeException(column, value, columnType);
         }
      }
   }
}
