package com.streamsets.pipeline.lib.parser.log;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.LogMode;
import com.streamsets.pipeline.config.OnParseError;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.dictionary.GrokDictionary;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util.Grok;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.commons.pool2.impl.GenericObjectPool;

public class LogDataParserFactory extends DataParserFactory {
   static final String KEY_PREFIX = "log.";
   public static final String RETAIN_ORIGINAL_TEXT_KEY = "log.retain.original.text";
   static final boolean RETAIN_ORIGINAL_TEXT_DEFAULT = false;
   public static final String APACHE_CUSTOMLOG_FORMAT_KEY = "log.apache.custom.log.format";
   static final String APACHE_CUSTOMLOG_FORMAT_DEFAULT = "%h %l %u %t \"%r\" %>s %b";
   public static final String REGEX_KEY = "log.regex";
   static final String REGEX_DEFAULT = "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)";
   public static final String REGEX_FIELD_PATH_TO_GROUP_KEY = "log.regex.fieldPath.to.group.name";
   static final Map REGEX_FIELD_PATH_TO_GROUP_DEFAULT = new HashMap();
   public static final String GROK_PATTERN_KEY = "log.grok.patterns";
   static final String GROK_PATTERN_DEFAULT = "%{COMMONAPACHELOG}";
   public static final String GROK_PATTERN_DEFINITION_KEY = "log.grok.pattern.definition";
   static final String GROK_PATTERN_DEFINITION_DEFAULT = "";
   public static final String LOG4J_FORMAT_KEY = "log.log4j.custom.log.format";
   static final String LOG4J_FORMAT_DEFAULT = "%d{ISO8601} %-5p %c{1} - %m";
   public static final String ON_PARSE_ERROR_KEY = "log.on.parse.error";
   public static final OnParseError ON_PARSE_ERROR_DEFAULT;
   public static final String LOG4J_TRIM_STACK_TRACES_TO_LENGTH_KEY = "log.log4j.trim.stack.trace.to.length";
   static final int LOG4J_TRIM_STACK_TRACES_TO_LENGTH_DEFAULT = 50;
   public static final String MULTI_LINES_KEY = "multiLines";
   public static final Boolean MULTI_LINES_DEFAULT;
   public static final Map CONFIGS;
   public static final Set MODES;
   private final ProtoConfigurableEntity.Context context;
   private final int maxObjectLen;
   private final LogMode logMode;
   private final boolean retainOriginalText;
   private final String customLogFormat;
   private final String regex;
   private final Map fieldPathToGroup;
   private final String grokPatternDefinition;
   private final List grokPatternList;
   private final List grokDictionaries;
   private final String log4jCustomLogFormat;
   private final OnParseError onParseError;
   private final int maxStackTraceLength;
   private final Map regexToPatternMap;
   private final GenericObjectPool currentLineBuilderPool;
   private final GenericObjectPool previousLineBuilderPool;

   public LogDataParserFactory(DataFactory.Settings settings) {
      super(settings);
      this.context = settings.getContext();
      this.maxObjectLen = settings.getMaxRecordLen();
      this.logMode = (LogMode)settings.getMode(LogMode.class);
      this.retainOriginalText = (Boolean)settings.getConfig("log.retain.original.text");
      this.customLogFormat = (String)settings.getConfig("log.apache.custom.log.format");
      this.regex = (String)settings.getConfig("log.regex");
      this.fieldPathToGroup = (Map)settings.getConfig("log.regex.fieldPath.to.group.name");
      this.grokPatternDefinition = (String)settings.getConfig("log.grok.pattern.definition");
      this.grokPatternList = (List)settings.getConfig("log.grok.patterns");
      this.grokDictionaries = Collections.emptyList();
      this.log4jCustomLogFormat = (String)settings.getConfig("log.log4j.custom.log.format");
      this.onParseError = (OnParseError)settings.getConfig("log.on.parse.error");
      this.maxStackTraceLength = (Integer)settings.getConfig("log.log4j.trim.stack.trace.to.length");
      this.regexToPatternMap = new HashMap();
      this.currentLineBuilderPool = this.getStringBuilderPool(settings);
      this.previousLineBuilderPool = this.getStringBuilderPool(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return this.createParser(id, this.createReader(is), Long.parseLong(offset));
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      return this.createParser(id, this.createReader(reader), offset);
   }

   public void destroy() {
      if (this.previousLineBuilderPool != null) {
         this.previousLineBuilderPool.close();
      }

      if (this.currentLineBuilderPool != null) {
         this.currentLineBuilderPool.close();
      }

      super.destroy();
   }

   private DataParser createParser(String id, OverrunReader reader, long offset) throws DataParserException {
      Utils.checkState(reader.getPos() == 0L, Utils.formatL("reader must be in position '0', it is at '{}'", new Object[]{reader.getPos()}));

      try {
         switch (this.logMode) {
            case COMMON_LOG_FORMAT:
               return new GrokParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.getMaxStackTraceLines(), this.createGroks(Arrays.asList("%{COMMONAPACHELOG}"), Collections.emptyList()), "Common Log Format", this.currentLineBuilderPool, this.previousLineBuilderPool);
            case COMBINED_LOG_FORMAT:
               return new GrokParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.getMaxStackTraceLines(), this.createGroks(Arrays.asList("%{COMBINEDAPACHELOG}"), Collections.emptyList()), "Combined Log Format", this.currentLineBuilderPool, this.previousLineBuilderPool);
            case APACHE_CUSTOM_LOG_FORMAT:
               return new GrokParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.getMaxStackTraceLines(), this.createGroks(Arrays.asList(ApacheCustomLogHelper.translateApacheLayoutToGrok(this.customLogFormat)), Collections.emptyList()), "Apache Access Log Format", this.currentLineBuilderPool, this.previousLineBuilderPool);
            case APACHE_ERROR_LOG_FORMAT:
               return new GrokParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.getMaxStackTraceLines(), this.createGroks(Arrays.asList("%{APACHE_ERROR_LOG}"), ImmutableList.of("apache-error-log")), "Apache Error Log Format", this.currentLineBuilderPool, this.previousLineBuilderPool);
            case REGEX:
               return new RegexParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.createPattern(this.regex), this.fieldPathToGroup, this.currentLineBuilderPool, this.previousLineBuilderPool);
            case GROK:
               return new GrokParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.getMaxStackTraceLines(), this.createGroks(this.grokPatternList, this.grokDictionaries), "Grok Format", this.currentLineBuilderPool, this.previousLineBuilderPool);
            case LOG4J:
               return new GrokParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.getMaxStackTraceLines(), this.createGroks(Arrays.asList(Log4jHelper.translateLog4jLayoutToGrok(this.log4jCustomLogFormat)), ImmutableList.of("log4j-log")), "Log4j Log Format", this.currentLineBuilderPool, this.previousLineBuilderPool);
            case CEF:
               return new CEFParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.currentLineBuilderPool, this.previousLineBuilderPool);
            case LEEF:
               return new LEEFParser(this.context, id, reader, offset, this.maxObjectLen, this.retainOriginalText, this.currentLineBuilderPool, this.previousLineBuilderPool);
            default:
               return null;
         }
      } catch (IOException var6) {
         throw new DataParserException(Errors.LOG_PARSER_00, new Object[]{id, offset, var6.toString(), var6});
      }
   }

   @VisibleForTesting
   private List createGroks(List<String> grokPatternList, List dictionaries) {
      List grokList = new ArrayList();
      List<String> grokPatternsToProcess = new ArrayList();
      grokPatternList.forEach((grokPatternItem) -> {
         if (this.regexToPatternMap.containsKey(grokPatternItem)) {
            grokList.add((Grok)this.regexToPatternMap.get(grokPatternItem));
         } else {
            grokPatternsToProcess.add(grokPatternItem);
         }

      });
      if (grokPatternsToProcess.isEmpty()) {
         return grokList;
      } else {
         GrokDictionary grokDictionary = new GrokDictionary();

         try {
            InputStream grogPatterns = this.getClass().getClassLoader().getResourceAsStream("grok-patterns");

            try {
               InputStream javaPatterns = this.getClass().getClassLoader().getResourceAsStream("java-log");

               try {
                  grokDictionary.addDictionary(grogPatterns);
                  grokDictionary.addDictionary(javaPatterns);
                  Iterator var8 = dictionaries.iterator();

                  while(var8.hasNext()) {
                     String dictionary = (String)var8.next();
                     InputStream dictionaryStream = this.getClass().getClassLoader().getResourceAsStream(dictionary);

                     try {
                        grokDictionary.addDictionary(dictionaryStream);
                     } catch (Throwable var16) {
                        if (dictionaryStream != null) {
                           try {
                              dictionaryStream.close();
                           } catch (Throwable var15) {
                              var16.addSuppressed(var15);
                           }
                        }

                        throw var16;
                     }

                     if (dictionaryStream != null) {
                        dictionaryStream.close();
                     }
                  }
               } catch (Throwable var17) {
                  if (javaPatterns != null) {
                     try {
                        javaPatterns.close();
                     } catch (Throwable var14) {
                        var17.addSuppressed(var14);
                     }
                  }

                  throw var17;
               }

               if (javaPatterns != null) {
                  javaPatterns.close();
               }
            } catch (Throwable var18) {
               if (grogPatterns != null) {
                  try {
                     grogPatterns.close();
                  } catch (Throwable var13) {
                     var18.addSuppressed(var13);
                  }
               }

               throw var18;
            }

            if (grogPatterns != null) {
               grogPatterns.close();
            }
         } catch (IOException var19) {
            throw new RuntimeException("Can't close resource stream", var19);
         }

         if (this.grokPatternDefinition != null && !this.grokPatternDefinition.isEmpty()) {
            grokDictionary.addDictionary(new StringReader(this.grokPatternDefinition));
         }

         grokDictionary.bind();
         grokPatternsToProcess.forEach((grokPatternItem) -> {
            Grok grok = grokDictionary.compileExpression(grokPatternItem);
            this.regexToPatternMap.put(grokPatternItem, grok);
            grokList.add(grok);
         });
         return grokList;
      }
   }

   @VisibleForTesting
   private Pattern createPattern(String regex) {
      if (this.regexToPatternMap.containsKey(regex)) {
         return (Pattern)this.regexToPatternMap.get(regex);
      } else {
         Pattern pattern = Pattern.compile(regex);
         this.regexToPatternMap.put(regex, pattern);
         return pattern;
      }
   }

   public int getMaxStackTraceLines() {
      switch (this.onParseError) {
         case ERROR:
            return -1;
         case IGNORE:
            return 0;
         case INCLUDE_AS_STACK_TRACE:
            return this.maxStackTraceLength;
         default:
            throw new IllegalArgumentException("Unexpected value for OnParseError");
      }
   }

   @VisibleForTesting
   GenericObjectPool getCurrentLineBuilderPool() {
      return this.currentLineBuilderPool;
   }

   @VisibleForTesting
   GenericObjectPool getPreviousLineBuilderPool() {
      return this.previousLineBuilderPool;
   }

   static {
      ON_PARSE_ERROR_DEFAULT = OnParseError.ERROR;
      MULTI_LINES_DEFAULT = false;
      Map configs = new HashMap();
      configs.put("log.retain.original.text", false);
      configs.put("log.apache.custom.log.format", "%h %l %u %t \"%r\" %>s %b");
      configs.put("log.regex", "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)");
      configs.put("log.regex.fieldPath.to.group.name", REGEX_FIELD_PATH_TO_GROUP_DEFAULT);
      configs.put("log.grok.pattern.definition", "");
      configs.put("log.grok.patterns", Arrays.asList("%{COMMONAPACHELOG}"));
      configs.put("log.log4j.custom.log.format", "%d{ISO8601} %-5p %c{1} - %m");
      configs.put("log.on.parse.error", ON_PARSE_ERROR_DEFAULT);
      configs.put("log.log4j.trim.stack.trace.to.length", 50);
      configs.put("multiLines", MULTI_LINES_DEFAULT);
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of(LogMode.class);
   }
}
