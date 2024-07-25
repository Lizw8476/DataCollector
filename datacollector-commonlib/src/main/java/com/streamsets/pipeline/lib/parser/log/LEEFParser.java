package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import java.io.IOException;
import java.util.regex.Matcher;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.pool2.impl.GenericObjectPool;

public class LEEFParser extends ExtendedFormatParser {
   private static final char LEEF_DEFAULT_SEP = '\t';

   public LEEFParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, int maxObjectLen, boolean retainOriginalText, GenericObjectPool currentLineBuilderPool, GenericObjectPool previousLineBuilderPool) throws IOException {
      super(context, readerId, reader, readerOffset, maxObjectLen, retainOriginalText, "LEEF", ExtendedFormatType.LEEF, currentLineBuilderPool, previousLineBuilderPool);
   }

   public Field getExtFormatVersion(String val) {
      double leefVersion = Double.parseDouble(StringUtils.substringAfter(val, ":"));
      return Field.create(leefVersion);
   }

   public int getNumHeaderFields(ExtendedFormatType formatType, Field formatVersion) {
      return 5;
   }

   public String getHeaderFieldName(int index) {
      switch (index) {
         case 1:
            return "vendor";
         case 2:
            return "product";
         case 3:
            return "version";
         case 4:
            return "eventId";
         default:
            throw new IllegalArgumentException("Invalid header index (" + index + ") while parsing record");
      }
   }

   protected char getExtensionAttrSeparator(Matcher m, int index, StringBuilder logLine) {
      char attrSep = '\t';
      if (m.find()) {
         String val = logLine.substring(index, m.start());
         if (val.length() == 1) {
            attrSep = val.charAt(0);
         } else {
            int hexStart = val.indexOf(120);
            if (hexStart == -1) {
               attrSep = (char)Integer.parseInt(val, 16);
            } else {
               attrSep = (char)Integer.parseInt(val.substring(hexStart + 1), 16);
            }
         }
      }

      return attrSep;
   }
}
