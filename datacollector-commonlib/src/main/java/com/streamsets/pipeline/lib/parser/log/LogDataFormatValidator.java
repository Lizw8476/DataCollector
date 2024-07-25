package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.config.LogMode;
import com.streamsets.pipeline.config.OnParseError;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.dictionary.GrokDictionary;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.exception.GrokCompilationException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class LogDataFormatValidator {
   private final LogMode logMode;
   private final int logMaxObjectLen;
   private final boolean logRetainOriginalLine;
   private final String customLogFormat;
   private final String regex;
   private final String grokPatternDefinition;
   private final List grokPatternList;
   private final Map fieldPathsToGroupName;
   private final boolean enableLog4jCustomLogFormat;
   private final String log4jCustomLogFormat;
   private final int maxStackTraceLines;
   private final OnParseError onParseError;
   private final String groupName;

   public LogDataFormatValidator(LogMode logMode, int logMaxObjectLen, boolean logRetainOriginalLine, String customLogFormat, String regex, String grokPatternDefinition, List grokPatternList, boolean enableLog4jCustomLogFormat, String log4jCustomLogFormat, OnParseError onParseError, int maxStackTraceLines, String groupName, Map fieldPathsToGroupName) {
      this.logMode = logMode;
      this.logMaxObjectLen = logMaxObjectLen;
      this.logRetainOriginalLine = logRetainOriginalLine;
      this.customLogFormat = customLogFormat;
      this.regex = regex;
      this.grokPatternDefinition = grokPatternDefinition;
      this.grokPatternList = grokPatternList;
      this.enableLog4jCustomLogFormat = enableLog4jCustomLogFormat;
      this.log4jCustomLogFormat = log4jCustomLogFormat;
      this.maxStackTraceLines = maxStackTraceLines;
      this.groupName = groupName;
      this.fieldPathsToGroupName = fieldPathsToGroupName;
      this.onParseError = onParseError;
   }

   public void populateBuilder(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(this.logMaxObjectLen)).setConfig("log.retain.original.text", this.logRetainOriginalLine)).setConfig("log.apache.custom.log.format", this.customLogFormat)).setConfig("log.regex", this.regex)).setConfig("log.regex.fieldPath.to.group.name", this.fieldPathsToGroupName)).setConfig("log.grok.pattern.definition", this.grokPatternDefinition)).setConfig("log.grok.patterns", this.grokPatternList)).setConfig("log.log4j.custom.log.format", this.log4jCustomLogFormat)).setConfig("log.on.parse.error", this.onParseError)).setConfig("log.log4j.trim.stack.trace.to.length", this.maxStackTraceLines)).setMode(this.logMode);
   }

   public void validateLogFormatConfig(ProtoConfigurableEntity.Context context, List issues) {
      this.validateLogFormatConfig(context, "", issues);
   }

   public void validateLogFormatConfig(ProtoConfigurableEntity.Context context, String configPrefix, List issues) {
      if (this.logMaxObjectLen == 0 || this.logMaxObjectLen < -1) {
         issues.add(context.createConfigIssue(this.groupName, configPrefix + "logMaxObjectLen", Errors.LOG_PARSER_04, new Object[]{this.logMaxObjectLen}));
      }

      if (this.maxStackTraceLines < 0) {
         issues.add(context.createConfigIssue(this.groupName, configPrefix + "maxStackTraceLines", Errors.LOG_PARSER_10, new Object[]{this.maxStackTraceLines}));
      }

      if (this.logMode == LogMode.APACHE_CUSTOM_LOG_FORMAT) {
         this.validateApacheCustomLogFormat(context, configPrefix, issues);
      } else if (this.logMode == LogMode.REGEX) {
         this.validateRegExFormat(context, configPrefix, issues);
      } else if (this.logMode == LogMode.GROK) {
         this.validateGrokPattern(context, configPrefix, issues);
      } else if (this.logMode == LogMode.LOG4J) {
         this.validateLog4jCustomLogFormat(context, configPrefix, issues);
      }

   }

   private void validateApacheCustomLogFormat(ProtoConfigurableEntity.Context context, String configPrefix, List issues) {
      if (this.customLogFormat != null && !this.customLogFormat.isEmpty()) {
         try {
            ApacheCustomLogHelper.translateApacheLayoutToGrok(this.customLogFormat);
         } catch (DataParserException var5) {
            issues.add(context.createConfigIssue(this.groupName, configPrefix + "customLogFormat", Errors.LOG_PARSER_06, new Object[]{this.customLogFormat, var5.toString(), var5}));
         }

      } else {
         issues.add(context.createConfigIssue(this.groupName, configPrefix + "customLogFormat", Errors.LOG_PARSER_05, new Object[]{this.customLogFormat}));
      }
   }

   private void validateLog4jCustomLogFormat(ProtoConfigurableEntity.Context context, String configPrefix, List issues) {
      if (this.enableLog4jCustomLogFormat) {
         if (this.log4jCustomLogFormat == null || this.log4jCustomLogFormat.isEmpty()) {
            issues.add(context.createConfigIssue(this.groupName, configPrefix + "log4jCustomLogFormat", Errors.LOG_PARSER_05, new Object[]{this.log4jCustomLogFormat}));
            return;
         }

         try {
            Log4jHelper.translateLog4jLayoutToGrok(this.log4jCustomLogFormat);
         } catch (DataParserException var5) {
            issues.add(context.createConfigIssue(this.groupName, configPrefix + "log4jCustomLogFormat", Errors.LOG_PARSER_06, new Object[]{this.log4jCustomLogFormat, var5.toString(), var5}));
         }
      }

   }

   private void validateRegExFormat(ProtoConfigurableEntity.Context context, String configPrefix, List issues) {
      try {
         Pattern compile = Pattern.compile(this.regex);
         Matcher matcher = compile.matcher(" ");
         int groupCount = matcher.groupCount();
         Iterator var7 = this.fieldPathsToGroupName.values().iterator();

         while(var7.hasNext()) {
            int group = (Integer)var7.next();
            if (group > groupCount) {
               issues.add(context.createConfigIssue(this.groupName, configPrefix + "fieldPathsToGroupName", Errors.LOG_PARSER_08, new Object[]{this.regex, groupCount, group}));
            }
         }
      } catch (PatternSyntaxException var9) {
         issues.add(context.createConfigIssue(this.groupName, configPrefix + "regex", Errors.LOG_PARSER_07, new Object[]{this.regex, var9.toString(), var9}));
      }

   }

   private void validateGrokPattern(ProtoConfigurableEntity.Context context, String configPrefix, List issues) {
      try {
         InputStream grogPatterns = this.getClass().getClassLoader().getResourceAsStream("grok-patterns");

         try {
            InputStream javaPatterns = this.getClass().getClassLoader().getResourceAsStream("java-log");

            try {
               GrokDictionary grokDictionary = new GrokDictionary();
               grokDictionary.addDictionary(grogPatterns);
               grokDictionary.addDictionary(javaPatterns);
               if (this.grokPatternDefinition != null && !this.grokPatternDefinition.isEmpty()) {
                  grokDictionary.addDictionary(new StringReader(this.grokPatternDefinition));
               }

               grokDictionary.bind();
               Iterator var7 = this.grokPatternList.iterator();

               while(var7.hasNext()) {
                  String grokPattern = (String)var7.next();
                  grokDictionary.compileExpression(grokPattern);
               }
            } catch (Throwable var11) {
               if (javaPatterns != null) {
                  try {
                     javaPatterns.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (javaPatterns != null) {
               javaPatterns.close();
            }
         } catch (Throwable var12) {
            if (grogPatterns != null) {
               try {
                  grogPatterns.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }
            }

            throw var12;
         }

         if (grogPatterns != null) {
            grogPatterns.close();
         }
      } catch (IOException | GrokCompilationException var13) {
         issues.add(context.createConfigIssue(this.groupName, configPrefix + "grokPatternDefinition", Errors.LOG_PARSER_11, new Object[]{this.grokPatternDefinition, var13.toString(), var13}));
      } catch (PatternSyntaxException var14) {
         issues.add(context.createConfigIssue(this.groupName, configPrefix + "regex", Errors.LOG_PARSER_09, new Object[]{this.regex, var14.toString(), var14}));
      }

   }
}
