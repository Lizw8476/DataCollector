package com.streamsets.service.parser;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.LogMode;
import com.streamsets.pipeline.config.LogModeChooserValues;
import com.streamsets.pipeline.config.OnParseError;
import com.streamsets.pipeline.config.OnParseErrorChooserValues;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.log.LogDataFormatValidator;
import com.streamsets.pipeline.lib.parser.log.RegExConfig;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import com.streamsets.pipeline.stage.common.DataFormatGroups;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogParserServiceConfig {
   private static final Logger LOG = LoggerFactory.getLogger(LogParserServiceConfig.class);
   private static final String DEFAULT_REGEX = "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)";
   private static final String DEFAULT_APACHE_CUSTOM_LOG_FORMAT = "%h %l %u %t \"%r\" %>s %b";
   private static final String DEFAULT_GROK_PATTERN = "%{COMMONAPACHELOG}";
   private static final String DEFAULT_LOG4J_CUSTOM_FORMAT = "%r [%t] %-5p %c %x - %m%n";
   private LogDataFormatValidator logDataFormatValidator;
   private DataParserFactory parserFactory;
   public int stringBuilderPoolSize;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "COMMON_LOG_FORMAT",
      label = "Log Format",
      description = "",
      displayPosition = 30,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(LogModeChooserValues.class)
   public LogMode logMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1024",
      label = "Max Line Length",
      description = "Longer lines are truncated",
      displayPosition = 40,
      group = "DATA_FORMAT",
      min = 1L,
      max = 2147483647L
   )
   public int logMaxObjectLen;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Retain Original Line",
      description = "Indicates if the original line of log should be retained in the record",
      displayPosition = 50,
      group = "DATA_FORMAT"
   )
   public boolean retainOriginalLine;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "%h %l %u %t \"%r\" %>s %b",
      label = "Custom Log Format",
      description = "",
      displayPosition = 60,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"APACHE_CUSTOM_LOG_FORMAT"}
   )
   public String customLogFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)",
      label = "Regular Expression",
      description = "The regular expression which is used to parse the log line.",
      displayPosition = 70,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"REGEX"}
   )
   public String regex;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field Path To RegEx Group Mapping",
      description = "Map groups in the regular expression to field paths",
      displayPosition = 80,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"REGEX"}
   )
   @ListBeanModel
   public List fieldPathsToGroupName;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      defaultValue = "",
      label = "Grok Pattern Definition",
      description = "Define your own grok patterns which will be used to parse the logs",
      displayPosition = 90,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"GROK"},
      mode = Mode.PLAIN_TEXT
   )
   public String grokPatternDefinition;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "[\"%{COMMONAPACHELOG}\"]",
      label = "Grok Patterns",
      description = "List of grok patterns. The first pattern that matches the log line is used to parse it",
      displayPosition = 100,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"GROK"}
   )
   public List<String> grokPatternList;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ERROR",
      label = "On Parse Error",
      description = "",
      displayPosition = 110,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"LOG4J"}
   )
   @ValueChooserModel(OnParseErrorChooserValues.class)
   public OnParseError onParseError;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "50",
      label = "Trim Stack Trace to Length",
      description = "Any line that does not match the expected pattern will be treated as a Stack trace as long as it is part of the same message. The stack trace will be trimmed to the specified number of lines.",
      displayPosition = 120,
      group = "DATA_FORMAT",
      dependsOn = "onParseError",
      triggeredByValue = {"INCLUDE_AS_STACK_TRACE"},
      min = 0L,
      max = 2147483647L
   )
   public int maxStackTraceLines;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Custom Log Format",
      description = "",
      displayPosition = 130,
      group = "DATA_FORMAT",
      dependsOn = "logMode",
      triggeredByValue = {"LOG4J"}
   )
   public boolean enableLog4jCustomLogFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "%r [%t] %-5p %c %x - %m%n",
      label = "Custom Log4J Format",
      description = "Specify your own custom log4j format.",
      displayPosition = 140,
      group = "DATA_FORMAT",
      dependsOn = "enableLog4jCustomLogFormat",
      triggeredByValue = {"true"}
   )
   public String log4jCustomLogFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      displayPosition = 150,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String charset;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Control Characters",
      description = "Use only if required as it impacts reading performance",
      displayPosition = 160,
      group = "DATA_FORMAT"
   )
   public boolean removeCtrlChars;

   public LogParserServiceConfig() {
      this.logMode = LogMode.COMMON_LOG_FORMAT;
      this.logMaxObjectLen = 1024;
      this.retainOriginalLine = false;
      this.customLogFormat = "%h %l %u %t \"%r\" %>s %b";
      this.regex = "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)";
      this.fieldPathsToGroupName = new ArrayList();
      this.grokPatternDefinition = "";
      this.grokPatternList = Arrays.asList("%{COMMONAPACHELOG}");
      this.onParseError = OnParseError.ERROR;
      this.maxStackTraceLines = 50;
      this.enableLog4jCustomLogFormat = false;
      this.log4jCustomLogFormat = "%r [%t] %-5p %c %x - %m%n";
      this.charset = "UTF-8";
      this.removeCtrlChars = false;
   }

   public LogMode getLogMode() {
      return this.logMode;
   }

   public int getLogMaxObjectLen() {
      return this.logMaxObjectLen;
   }

   public boolean isRetainOriginalLine() {
      return this.retainOriginalLine;
   }

   public String getCustomLogFormat() {
      return this.customLogFormat;
   }

   public String getRegex() {
      return this.regex;
   }

   public List getFieldPathsToGroupName() {
      return this.fieldPathsToGroupName;
   }

   public String getGrokPatternDefinition() {
      return this.grokPatternDefinition;
   }

   public List getGrokPatternList() {
      return (List)this.grokPatternList.stream().filter((grokPattern) -> {
         return grokPattern != null && !grokPattern.isEmpty();
      }).collect(Collectors.toList());
   }

   public OnParseError getOnParseError() {
      return this.onParseError;
   }

   public int getMaxStackTraceLines() {
      return this.maxStackTraceLines;
   }

   public boolean isEnableLog4jCustomLogFormat() {
      return this.enableLog4jCustomLogFormat;
   }

   public String getLog4jCustomLogFormat() {
      return this.log4jCustomLogFormat;
   }

   public String getCharset() {
      return this.charset;
   }

   public boolean isRemoveCtrlChars() {
      return this.removeCtrlChars;
   }

   public DataParserFactory getParserFactory() {
      return this.parserFactory;
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, List issues) {
      return this.init(context, dataFormat, stageGroup, DataFormatConstants.MAX_OVERRUN_LIMIT, false, issues);
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, int overrunLimit, boolean multiLines, List issues) {
      Preconditions.checkState(dataFormat != null, "dataFormat cannot be NULL");
      this.stringBuilderPoolSize = context.getConfiguration().get("pipeline.max.runners.count", 50);
      this.validateLogFormat(context, issues);
      return this.validateDataParser(context, dataFormat, stageGroup, overrunLimit, multiLines, issues);
   }

   private void validateLogFormat(ProtoConfigurableEntity.Context context, List issues) {
      this.logDataFormatValidator = new LogDataFormatValidator(this.logMode, this.logMaxObjectLen, this.retainOriginalLine, this.customLogFormat, this.regex, this.grokPatternDefinition, this.getGrokPatternList(), this.enableLog4jCustomLogFormat, this.log4jCustomLogFormat, this.onParseError, this.maxStackTraceLines, DataFormatGroups.DATA_FORMAT.name(), getFieldPathToGroupMap(this.fieldPathsToGroupName));
      this.logDataFormatValidator.validateLogFormatConfig(context, issues);
   }

   private boolean validateDataParser(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, int overrunLimit, boolean multiLines, List issues) {
      boolean valid = true;
      DataParserFactoryBuilder builder = new DataParserFactoryBuilder(context, dataFormat.getParserFormat());

      Charset fileCharset;
      try {
         fileCharset = Charset.forName(this.charset);
      } catch (UnsupportedCharsetException var12) {
         fileCharset = StandardCharsets.UTF_8;
         issues.add(context.createConfigIssue(stageGroup, "charset", DataFormatErrors.DATA_FORMAT_05, new Object[]{this.charset}));
         valid = false;
      }

      builder.setCharset(fileCharset);
      builder.setOverRunLimit(overrunLimit);
      builder.setRemoveCtrlChars(this.removeCtrlChars);
      this.buildLogParser(builder, multiLines);

      try {
         this.parserFactory = builder.build();
      } catch (Exception var11) {
         LOG.error("Can't create parserFactory", var11);
         issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_06, new Object[]{var11.toString(), var11}));
         valid = false;
      }

      return valid;
   }

   private void buildLogParser(DataParserFactoryBuilder builder, boolean multiLines) {
      ((DataParserFactoryBuilder)builder.setStringBuilderPoolSize(this.stringBuilderPoolSize)).setConfig("multiLines", multiLines);
      this.logDataFormatValidator.populateBuilder(builder);
   }

   private static Map getFieldPathToGroupMap(List fieldPathsToGroupName) {
      if (fieldPathsToGroupName == null) {
         return new HashMap();
      } else {
         Map fieldPathToGroup = new HashMap();
         Iterator var2 = fieldPathsToGroupName.iterator();

         while(var2.hasNext()) {
            RegExConfig r = (RegExConfig)var2.next();
            fieldPathToGroup.put(r.fieldPath, r.group);
         }

         return fieldPathToGroup;
      }
   }
}
