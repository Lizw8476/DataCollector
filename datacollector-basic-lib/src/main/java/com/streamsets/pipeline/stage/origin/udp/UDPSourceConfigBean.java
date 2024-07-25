package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.DatagramMode;
import com.streamsets.pipeline.config.DatagramModeChooserValues;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesModeChooserValues;
import com.streamsets.pipeline.lib.parser.net.raw.RawDataMode;
import com.streamsets.pipeline.lib.parser.net.raw.RawDataModeChooserValues;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import com.streamsets.pipeline.lib.parser.udp.ParserConfig;
import com.streamsets.pipeline.lib.parser.udp.ParserConfigKey;
import com.streamsets.pipeline.lib.parser.udp.collectd.CollectdParser;
import com.streamsets.pipeline.lib.parser.udp.netflow.NetflowParser;
import com.streamsets.pipeline.lib.parser.udp.separated.SeparatedDataParser;
import com.streamsets.pipeline.lib.parser.udp.syslog.SyslogParser;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;
import io.netty.channel.epoll.Epoll;
import java.io.File;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import org.apache.commons.lang3.StringEscapeUtils;

public class UDPSourceConfigBean {
   public static final String DEFAULT_RAW_DATA_MODE_STR = "CHARACTER";
   public static final RawDataMode DEFAULT_RAW_DATA_MODE = RawDataMode.valueOf("CHARACTER");
   public static final String DEFAULT_RAW_DATA_CHARSET = "UTF-8";
   public static final String DEFAULT_RAW_DATA_OUTPUT_FIELD = "/data";
   public static final String DEFAULT_RAW_DATA_MULTI_VALUES_BEHAVIOR_STR = "FIRST_ONLY";
   public static final MultipleValuesBehavior DEFAULT_RAW_DATA_MULTI_VALUES_BEHAVIOR = MultipleValuesBehavior.valueOf("FIRST_ONLY");
   public static final String DEFAULT_RAW_DATA_SEPARATOR_BYTES = "\\u000A";
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Port",
      defaultValue = "[\"9995\"]",
      description = "Port to listen on",
      group = "UDP",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public List ports;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Native Transports (epoll)",
      description = "Use multiple receiver threads for each port. Only available on 64-bit Linux systems",
      defaultValue = "false",
      group = "UDP",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean enableEpoll;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Number of Receiver Threads",
      description = "Number of receiver threads for each port.  This controls the number of epoll threads bound to each port.",
      defaultValue = "1",
      group = "UDP",
      dependsOn = "enableEpoll",
      triggeredByValue = {"true"},
      displayPosition = 16,
      displayMode = DisplayMode.ADVANCED
   )
   public int numThreads;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      defaultValue = "SYSLOG",
      group = "UDP",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(DatagramModeChooserValues.class)
   public DatagramMode dataFormat;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (messages)",
      group = "UDP",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      max = 2147483647L
   )
   public int batchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Batch Wait Time (ms)",
      description = "Max time to wait for data before sending a batch",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "UDP",
      min = 1L,
      max = 2147483647L
   )
   public int maxWaitTime;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      displayPosition = 5,
      displayMode = DisplayMode.ADVANCED,
      group = "SYSLOG",
      dependsOn = "dataFormat",
      triggeredByValue = {"SYSLOG"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String syslogCharset;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "TypesDB File Path",
      description = "User-specified TypesDB file. Overrides the included version.",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "COLLECTD",
      dependsOn = "dataFormat",
      triggeredByValue = {"COLLECTD"}
   )
   public String typesDbPath;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Convert Hi-Res Time & Interval",
      description = "Converts high resolution time format interval and timestamp to unix time in (ms).",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "COLLECTD",
      dependsOn = "dataFormat",
      triggeredByValue = {"COLLECTD"}
   )
   public boolean convertTime;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Exclude Interval",
      description = "Excludes the interval field from output records.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "COLLECTD",
      dependsOn = "dataFormat",
      triggeredByValue = {"COLLECTD"}
   )
   public boolean excludeInterval;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Auth File",
      description = "",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "COLLECTD",
      dependsOn = "dataFormat",
      triggeredByValue = {"COLLECTD"}
   )
   public String authFilePath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "COLLECTD",
      dependsOn = "dataFormat",
      triggeredByValue = {"COLLECTD"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String collectdCharset;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "RAW_AND_INTERPRETED",
      label = "Record Generation Mode",
      description = "Determines the data that is included in the record generated from a flow. Only applies to NetFlow 9.",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "NETFLOW_V9",
      dependsOn = "dataFormat",
      triggeredByValue = {"NETFLOW"}
   )
   @ValueChooserModel(OutputValuesModeChooserValues.class)
   public OutputValuesMode netflowOutputValuesMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Max Templates in Cache",
      description = "Controls the maximum number of templates to cache from all sources. Additional templates received when this limit is reached cause the eviction of existing templates, least recently used first. Leave as -1 for unlimited. Only applies to NetFlow 9.",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "NETFLOW_V9",
      dependsOn = "dataFormat",
      triggeredByValue = {"NETFLOW"}
   )
   public int maxTemplateCacheSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Template Cache Timeout (ms)",
      description = "Controls the maximum length of time flow templates are cached, after last being used to parse a data flow. Leave as -1 for unlimited (never expires). Only applies to NetFlow 9.",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "NETFLOW_V9",
      dependsOn = "dataFormat",
      triggeredByValue = {"NETFLOW"}
   )
   public int templateCacheTimeoutMs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CHARACTER",
      label = "Raw Data Mode",
      description = "The mode that controls how the raw packet data should be treated (character-based or binary). This selection determines what type of field will be created.",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "RAW_DATA",
      dependsOn = "dataFormat",
      triggeredByValue = {"RAW_DATA"}
   )
   @ValueChooserModel(RawDataModeChooserValues.class)
   public RawDataMode rawDataMode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      description = "The character set used to interpret character-based separated data.",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "RAW_DATA",
      dependsOn = "rawDataMode",
      triggeredByValue = {"CHARACTER"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String rawDataCharset;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/data",
      label = "Output field path",
      description = "The output field path to place the separated data values into.",
      displayPosition = 150,
      displayMode = DisplayMode.BASIC,
      group = "RAW_DATA",
      dependsOn = "dataFormat",
      triggeredByValue = {"RAW_DATA"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String rawDataOutputField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values produced by the parser after applying the separator.",
      defaultValue = "FIRST_ONLY",
      displayPosition = 160,
      displayMode = DisplayMode.BASIC,
      group = "RAW_DATA",
      dependsOn = "dataFormat",
      triggeredByValue = {"RAW_DATA"}
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior rawDataMultipleValuesBehavior;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Data Separator",
      description = "The bytes to use to separate data in the UDP packet.  If multiple values are found in a packet after applying this separator, then the Multiple Values Behavior setting comes into play..  Specify byte literals using using Java Unicode syntax (\"\\uxxxx\").  To capture the entire UDP packet (i.e. do not split using any delimiter), leave this blank.  Defaults to line feed (000A).",
      defaultValue = "\\u000A",
      group = "RAW_DATA",
      dependsOn = "dataFormat",
      triggeredByValue = {"RAW_DATA"},
      displayPosition = 170,
      displayMode = DisplayMode.BASIC
   )
   public String rawDataSeparatorBytes;
   private ParserConfig parserConfig;
   private boolean privilegedPortUsage;
   private final List addresses;
   private AbstractParser parser;

   public UDPSourceConfigBean() {
      this.netflowOutputValuesMode = NetflowDataParserFactory.DEFAULT_OUTPUT_VALUES_MODE;
      this.maxTemplateCacheSize = NetflowDataParserFactory.DEFAULT_MAX_TEMPLATE_CACHE_SIZE;
      this.templateCacheTimeoutMs = NetflowDataParserFactory.DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS;
      this.rawDataMode = DEFAULT_RAW_DATA_MODE;
      this.rawDataCharset = "UTF-8";
      this.rawDataOutputField = "/data";
      this.rawDataMultipleValuesBehavior = DEFAULT_RAW_DATA_MULTI_VALUES_BEHAVIOR;
      this.rawDataSeparatorBytes = "\\u000A";
      this.parserConfig = new ParserConfig();
      this.addresses = new LinkedList();
   }

   public boolean isPrivilegedPortUsage() {
      return this.privilegedPortUsage;
   }

   public List getAddresses() {
      return this.addresses;
   }

   public AbstractParser getParser() {
      return this.parser;
   }

   public boolean init(Stage.Context context, List issues) {
      boolean valid = true;
      switch (this.dataFormat) {
         case SYSLOG:
            this.parserConfig.put(ParserConfigKey.CHARSET, this.syslogCharset);
            break;
         case COLLECTD:
            this.parserConfig.put(ParserConfigKey.CHARSET, this.collectdCharset);
            break;
         case RAW_DATA:
            this.parserConfig.put(ParserConfigKey.CHARSET, this.rawDataCharset);
            this.parserConfig.put(ParserConfigKey.RAW_DATA_MODE, this.rawDataMode);
            this.parserConfig.put(ParserConfigKey.RAW_DATA_MULTIPLE_VALUES_BEHAVIOR, this.rawDataMultipleValuesBehavior);
            this.parserConfig.put(ParserConfigKey.RAW_DATA_OUTPUT_FIELD_PATH, this.rawDataOutputField);
            this.parserConfig.put(ParserConfigKey.RAW_DATA_SEPARATOR_BYTES, StringEscapeUtils.unescapeJava(this.rawDataSeparatorBytes).getBytes());
            break;
         case NETFLOW:
            this.parserConfig.put(ParserConfigKey.NETFLOW_OUTPUT_VALUES_MODE, this.netflowOutputValuesMode);
            this.parserConfig.put(ParserConfigKey.NETFLOW_MAX_TEMPLATE_CACHE_SIZE, this.maxTemplateCacheSize);
            this.parserConfig.put(ParserConfigKey.NETFLOW_TEMPLATE_CACHE_TIMEOUT_MS, this.templateCacheTimeoutMs);
      }

      this.parserConfig.put(ParserConfigKey.CONVERT_TIME, this.convertTime);
      this.parserConfig.put(ParserConfigKey.TYPES_DB_PATH, this.typesDbPath);
      this.parserConfig.put(ParserConfigKey.EXCLUDE_INTERVAL, this.excludeInterval);
      this.parserConfig.put(ParserConfigKey.AUTH_FILE_PATH, this.authFilePath);
      if (this.enableEpoll && !Epoll.isAvailable()) {
         issues.add(context.createConfigIssue(Groups.UDP.name(), "enableEpoll", Errors.UDP_08, new Object[0]));
      }

      int port;
      if (this.ports.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.UDP.name(), "ports", Errors.UDP_02, new Object[0]));
      } else {
         Iterator var4 = this.ports.iterator();

         while(var4.hasNext()) {
            String candidatePort = (String)var4.next();

            try {
               port = Integer.parseInt(candidatePort.trim());
               if (port > 0 && port < 65536) {
                  if (port < 1024) {
                     this.privilegedPortUsage = true;
                  }

                  this.addresses.add(new InetSocketAddress(port));
               } else {
                  issues.add(context.createConfigIssue(Groups.UDP.name(), "ports", Errors.UDP_03, new Object[]{port}));
               }
            } catch (NumberFormatException var7) {
               issues.add(context.createConfigIssue(Groups.UDP.name(), "ports", Errors.UDP_03, new Object[]{candidatePort}));
            }
         }
      }

      Charset charset;
      switch (this.dataFormat) {
         case SYSLOG:
            charset = this.validateCharset(Groups.SYSLOG.name(), context, issues);
            this.parser = new SyslogParser(context, charset);
            break;
         case COLLECTD:
            charset = this.validateCharset(Groups.COLLECTD.name(), context, issues);
            this.checkCollectdParserConfigs(context, issues);
            if (issues.isEmpty()) {
               this.parser = new CollectdParser(context, this.parserConfig.getBoolean(ParserConfigKey.CONVERT_TIME), this.parserConfig.getString(ParserConfigKey.TYPES_DB_PATH), this.parserConfig.getBoolean(ParserConfigKey.EXCLUDE_INTERVAL), this.parserConfig.getString(ParserConfigKey.AUTH_FILE_PATH), charset);
            }
            break;
         case RAW_DATA:
            charset = this.validateCharset(Groups.RAW_DATA.name(), context, issues);
            this.parser = new SeparatedDataParser(context, (RawDataMode)this.parserConfig.get(ParserConfigKey.RAW_DATA_MODE), charset, this.parserConfig.getString(ParserConfigKey.RAW_DATA_OUTPUT_FIELD_PATH), (MultipleValuesBehavior)this.parserConfig.get(ParserConfigKey.RAW_DATA_MULTIPLE_VALUES_BEHAVIOR), (byte[])this.parserConfig.get(ParserConfigKey.RAW_DATA_SEPARATOR_BYTES));
            break;
         case NETFLOW:
            int maxTemplateCacheSize = this.parserConfig.getInteger(ParserConfigKey.NETFLOW_MAX_TEMPLATE_CACHE_SIZE);
            port = this.parserConfig.getInteger(ParserConfigKey.NETFLOW_TEMPLATE_CACHE_TIMEOUT_MS);
            NetflowDataParserFactory.validateConfigs(context, issues, Groups.NETFLOW_V9.name(), "", maxTemplateCacheSize, port);
            this.parser = new NetflowParser(context, (OutputValuesMode)this.parserConfig.get(ParserConfigKey.NETFLOW_OUTPUT_VALUES_MODE), maxTemplateCacheSize, port);
            break;
         default:
            issues.add(context.createConfigIssue(Groups.UDP.name(), "dataFormat", Errors.UDP_01, new Object[]{this.dataFormat}));
      }

      return valid;
   }

   private Charset validateCharset(String groupName, Stage.Context context, List issues) {
      Charset charset;
      try {
         charset = Charset.forName(this.parserConfig.getString(ParserConfigKey.CHARSET));
      } catch (UnsupportedCharsetException var6) {
         charset = StandardCharsets.UTF_8;
         issues.add(context.createConfigIssue(groupName, "charset", Errors.UDP_04, new Object[]{charset}));
      }

      return charset;
   }

   private void checkCollectdParserConfigs(Stage.Context context, List issues) {
      String typesDbLocation = this.parserConfig.getString(ParserConfigKey.TYPES_DB_PATH);
      if (!typesDbLocation.isEmpty()) {
         File typesDbFile = new File(typesDbLocation);
         if (!typesDbFile.canRead() || !typesDbFile.isFile()) {
            issues.add(context.createConfigIssue(Groups.COLLECTD.name(), "typesDbPath", Errors.UDP_05, new Object[]{typesDbLocation}));
         }
      }

      String authFileLocation = this.parserConfig.getString(ParserConfigKey.AUTH_FILE_PATH);
      if (!authFileLocation.isEmpty()) {
         File authFile = new File(authFileLocation);
         if (!authFile.canRead() || !authFile.isFile()) {
            issues.add(context.createConfigIssue(Groups.COLLECTD.name(), "authFilePath", Errors.UDP_06, new Object[]{authFileLocation}));
         }
      }

   }
}
