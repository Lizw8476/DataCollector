package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util.Grok;
import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.pool2.impl.GenericObjectPool;

public class GrokParser extends LogCharDataParser {
   private final List compiledPatterns;
   private final String formatName;

   public GrokParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, int maxObjectLen, boolean retainOriginalText, int maxStackTraceLines, List compiledPattern, String formatName, GenericObjectPool currentLineBuilderPool, GenericObjectPool previousLineBuilderPool) throws IOException {
      super(context, readerId, reader, readerOffset, maxObjectLen, retainOriginalText, maxStackTraceLines, currentLineBuilderPool, previousLineBuilderPool);
      this.compiledPatterns = compiledPattern;
      this.formatName = formatName;
   }

   public Map<String, Field> parseLogLine(StringBuilder logLine) throws DataParserException {
      Iterator var3 = this.compiledPatterns.iterator();

      Map namedGroupToValuesMap;
      do {
         if (!var3.hasNext()) {
            this.handleNoMatch(logLine.toString());
            return null;
         }

         Grok compiledPattern = (Grok)var3.next();
         namedGroupToValuesMap = compiledPattern.extractNamedGroups(logLine.toString());
      } while(namedGroupToValuesMap == null);

      Map map = new LinkedHashMap();
      Iterator var6 = namedGroupToValuesMap.entrySet().iterator();

      while(var6.hasNext()) {
         Map.Entry e = (Map.Entry)var6.next();
         map.put((String)e.getKey(), Field.create((String)e.getValue()));
      }

      return map;
   }

   protected void handleNoMatch(String logLine) throws DataParserException {
      throw new DataParserException(Errors.LOG_PARSER_03, new Object[]{logLine, this.formatName});
   }
}
