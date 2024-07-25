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
import org.apache.commons.pool2.impl.GenericObjectPool;

public class RegexParser extends LogCharDataParser {
   private final Pattern pattern;
   private final Map<String, Integer> fieldToGroupMap;

   public RegexParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, int maxObjectLen, boolean retainOriginalText, Pattern pattern, Map fieldToGroupMap, GenericObjectPool currentLineBuilderPool, GenericObjectPool previousLineBuilderPool) throws IOException {
      super(context, readerId, reader, readerOffset, maxObjectLen, retainOriginalText, -1, currentLineBuilderPool, previousLineBuilderPool);
      this.fieldToGroupMap = fieldToGroupMap;
      this.pattern = pattern;
   }

   protected Map<String, Field> parseLogLine(StringBuilder sb) throws DataParserException {
      Matcher m = this.pattern.matcher(sb.toString());
      if (!m.find()) {
         throw new DataParserException(Errors.LOG_PARSER_03, new Object[]{sb.toString(), "Regular Expression - " + this.pattern.pattern()});
      } else {
         Map map = new HashMap();
         Iterator var4 = this.fieldToGroupMap.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry e = (Map.Entry)var4.next();
            map.put((String)e.getKey(), Field.create(m.group((Integer)e.getValue())));
         }

         return map;
      }
   }
}
