package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import java.io.IOException;
import java.util.regex.Matcher;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.pool2.impl.GenericObjectPool;

public class CEFParser extends ExtendedFormatParser {
   private static final char CEF_DEFAULT_SEP = ' ';

   public CEFParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, int maxObjectLen, boolean retainOriginalText, GenericObjectPool currentLineBuilderPool, GenericObjectPool previousLineBuilderPool) throws IOException {
      super(context, readerId, reader, readerOffset, maxObjectLen, retainOriginalText, "CEF", ExtendedFormatType.CEF, currentLineBuilderPool, previousLineBuilderPool);
   }

   public Field getExtFormatVersion(String val) {
      int cefVersion = Integer.parseInt(StringUtils.substringAfter(val, ":"));
      return Field.create(cefVersion);
   }

   public int getNumHeaderFields(ExtendedFormatType formatType, Field formatVersion) {
      return 7;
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
            return "signature";
         case 5:
            return "name";
         case 6:
            return "severity";
         default:
            throw new IllegalArgumentException("Invalid header index (" + index + ") while parsing record");
      }
   }

   protected char getExtensionAttrSeparator(Matcher m, int index, StringBuilder logLine) {
      return ' ';
   }
}
