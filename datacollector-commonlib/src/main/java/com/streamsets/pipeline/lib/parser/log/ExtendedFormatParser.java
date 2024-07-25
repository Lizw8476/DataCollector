package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.pool2.impl.GenericObjectPool;

public abstract class ExtendedFormatParser extends LogCharDataParser {
   private static final String HEADER_REGEX = "(?<!\\\\)\\|";
   private static final String EXT_REGEX = "(?<!\\\\)=";
   static final Pattern HEADER_PATTERN = Pattern.compile("(?<!\\\\)\\|");
   static final Pattern EXT_PATTERN = Pattern.compile("(?<!\\\\)=");
   private final String formatName;
   private final ExtendedFormatType formatType;

   public ExtendedFormatParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, int maxObjectLen, boolean retainOriginalText, String formatName, ExtendedFormatType formatType, GenericObjectPool currentLineBuilderPool, GenericObjectPool previousLineBuilderPool) throws IOException {
      super(context, readerId, reader, readerOffset, maxObjectLen, retainOriginalText, -1, currentLineBuilderPool, previousLineBuilderPool);
      this.formatName = formatName;
      this.formatType = formatType;
   }

   abstract Field getExtFormatVersion(String var1);

   abstract int getNumHeaderFields(ExtendedFormatType var1, Field var2);

   abstract String getHeaderFieldName(int var1);

   abstract char getExtensionAttrSeparator(Matcher var1, int var2, StringBuilder var3);

   public Map<String, Field> parseLogLine(StringBuilder logLine) throws DataParserException {
      Map map = new HashMap();
      Matcher m = HEADER_PATTERN.matcher(logLine);
      int counter = 0;
      int index = 0;

      int headerCount;
      for(headerCount = 1; counter < headerCount && m.find(); ++counter) {
         String val = logLine.substring(index, m.start());
         if (counter == 0) {
            Field formatVersion = this.getExtFormatVersion(val);
            map.put(this.formatType.label + "Version", formatVersion);
            headerCount = this.getNumHeaderFields(this.formatType, formatVersion);
         } else {
            map.put(this.getHeaderFieldName(counter), Field.create(val));
         }

         index = m.end();
      }

      if (counter < headerCount) {
         throw new DataParserException(Errors.LOG_PARSER_12, new Object[]{this.formatName, headerCount, counter});
      } else {
         char attrSeparator = this.getExtensionAttrSeparator(m, index, logLine);
         if (!m.hitEnd()) {
            index = m.end();
         }

         int offset = 0;
         if (!Character.isWhitespace(attrSeparator)) {
            offset = 1;
         }

         Map extMap = new HashMap();
         Map labelMap = new HashMap();
         String ext = logLine.substring(index);
         m = EXT_PATTERN.matcher(ext);
         index = 0;
         String key = null;

         String value;
         while(m.find()) {
            if (key == null) {
               key = ext.substring(index, m.start());
               index = m.end();
               if (!m.find()) {
                  break;
               }
            }

            value = ext.substring(index, m.start());
            index = m.end();
            int lastSepIndex = value.lastIndexOf(attrSeparator);
            if (lastSepIndex >= 0) {
               String temp = value.substring(0, lastSepIndex).trim();
               this.putLabelIntoAppropriateMap(labelMap, extMap, key, temp);
               key = value.substring(lastSepIndex + offset).trim();
            }
         }

         value = ext.substring(index);
         this.putLabelIntoAppropriateMap(labelMap, extMap, key, value);
         Iterator var19 = labelMap.entrySet().iterator();

         while(var19.hasNext()) {
            Map.Entry label = (Map.Entry)var19.next();
            if (extMap.containsKey(label.getKey())) {
               Field field = (Field)extMap.remove(label.getKey());
               extMap.put((String)label.getValue(), field);
            }
         }

         map.put("extensions", Field.create(extMap));
         return map;
      }
   }

   void putLabelIntoAppropriateMap(Map labelMap, Map extMap, String key, String value) {
      if (key.endsWith("Label")) {
         labelMap.put(StringUtils.substringBefore(key, "Label"), value);
      } else {
         extMap.put(key, Field.create(value));
      }

   }
}
