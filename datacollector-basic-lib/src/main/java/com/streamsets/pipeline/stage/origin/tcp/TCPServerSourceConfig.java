package com.streamsets.pipeline.stage.origin.tcp;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesModeChooserValues;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogFramingMode;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogFramingModeChooserValues;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;

public class TCPServerSourceConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT",
      dependsOn = "tcpMode",
      triggeredByValue = {"DELIMITED_RECORDS", "CHARACTER_BASED_LENGTH_FIELD", "FLUME_AVRO_IPC"}
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfigBean = new TlsConfigBean();
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Port",
      defaultValue = "[\"9999\"]",
      description = "Port to listen on",
      group = "TCP",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC
   )
   public List ports;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bind Address",
      defaultValue = "0.0.0.0",
      description = "Bind address for opening listener.",
      dependsOn = "tcpMode",
      triggeredByValue = {"FLUME_AVRO_IPC"},
      group = "TCP",
      displayPosition = 4,
      displayMode = DisplayMode.BASIC
   )
   public String bindAddress;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Enable Native Transports (Epoll)",
      description = "Enable epoll transports.  Multithreaded performance will be significantly higher with this option. Only available on 64-bit Linux systems",
      defaultValue = "false",
      group = "TCP",
      displayPosition = 5,
      displayMode = DisplayMode.ADVANCED
   )
   public boolean enableEpoll;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Number of Receiver Threads",
      description = "Number of receiver threads for each port. It should be based on the CPU cores expected to be dedicated to the pipeline",
      defaultValue = "1",
      min = 1L,
      group = "TCP",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public int numThreads;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "TCP Mode",
      description = "The mode the TCP server operates in, based on the expected input data format",
      defaultValue = "SYSLOG",
      group = "TCP",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(TCPModeChooserValues.class)
   public TCPMode tcpMode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Syslog Message Transfer Framing Mode",
      description = "The TCP syslog message transfer mode to be used, as defined in RFC 6587.  Method change is not allowed (i.e. must be consistent between all clients and sessions).",
      defaultValue = "OCTET_COUNTING",
      group = "SYSLOG",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      dependsOn = "tcpMode",
      triggeredByValue = {"SYSLOG"}
   )
   @ValueChooserModel(SyslogFramingModeChooserValues.class)
   public SyslogFramingMode syslogFramingMode;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Non-transparent-framing Separator",
      description = "When using non-transparent-framing, this is the separator character that will appear between separate syslog messages.  Specify using Java Unicode syntax (\"\\uxxxx\").  Defaults to line feed (000A).",
      defaultValue = "\\u000A",
      group = "SYSLOG",
      dependsOn = "syslogFramingMode",
      triggeredByValue = {"NON_TRANSPARENT_FRAMING"},
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String nonTransparentFramingSeparatorCharStr;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      description = "The character encoding that Syslog messages will have",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "SYSLOG",
      dependsOn = "tcpMode",
      triggeredByValue = {"SYSLOG"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String syslogCharset;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Record separator",
      description = "When using delimited records mode, these are the separator characters that will appear between separate records.  Use Java Unicode syntax (\"\\uxxxx\") for special characters.  Defaults to line feed (000A).",
      defaultValue = "\\u000A",
      group = "TCP",
      dependsOn = "tcpMode",
      triggeredByValue = {"DELIMITED_RECORDS"},
      displayPosition = 60,
      displayMode = DisplayMode.BASIC
   )
   public String recordSeparatorStr;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      description = "The character encoding that the character data with length prefix messages use. Note that the length digits themselves, plus space, must be in a single byte encoding.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "TCP",
      dependsOn = "tcpMode",
      triggeredByValue = {"CHARACTER_BASED_LENGTH_FIELD"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String lengthFieldCharset;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "RAW_AND_INTERPRETED",
      label = "Record Generation Mode",
      description = "Determines the data that is included in the record generated from a flow. Only applies to NetFlow 9.",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      group = "NETFLOW_V9",
      dependsOn = "tcpMode",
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
      displayPosition = 92,
      displayMode = DisplayMode.ADVANCED,
      group = "NETFLOW_V9",
      dependsOn = "tcpMode",
      triggeredByValue = {"NETFLOW"}
   )
   public int maxTemplateCacheSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Template Cache Timeout (ms)",
      description = "Controls the maximum length of time flow templates are cached, after last being used to parse a data flow. Leave as -1 for unlimited (never expires). Only applies to NetFlow 9.",
      displayPosition = 95,
      displayMode = DisplayMode.ADVANCED,
      group = "NETFLOW_V9",
      dependsOn = "tcpMode",
      triggeredByValue = {"NETFLOW"}
   )
   public int templateCacheTimeoutMs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (messages)",
      group = "TCP",
      displayPosition = 100,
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
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "TCP",
      min = 1L,
      max = 2147483647L
   )
   public int maxWaitTime;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "4096",
      label = "Max Message Size (bytes)",
      description = "Max message size in bytes",
      displayPosition = 150,
      displayMode = DisplayMode.ADVANCED,
      group = "TCP",
      min = 1L,
      max = 2147483647L
   )
   public int maxMessageSize;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      description = "The character set to be used when sending ack messages back to client",
      displayPosition = 200,
      displayMode = DisplayMode.ADVANCED,
      group = "TCP"
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String ackMessageCharset;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Ack Time Zone",
      description = "Time zone to use for ack message evaluation (if time or time now ELs are used)",
      displayPosition = 210,
      displayMode = DisplayMode.BASIC,
      group = "TCP"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Record Processed Ack Message",
      description = "Acknowledgement message to be sent back to the client upon each successfully processed record.",
      displayPosition = 250,
      displayMode = DisplayMode.BASIC,
      group = "TCP",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String recordProcessedAckMessage;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Batch Completed Ack Message",
      description = "Acknowledgement message to be sent back to the client upon each successfully completed batch. The record in the EL context is the last record processed in the batch.",
      displayPosition = 260,
      displayMode = DisplayMode.BASIC,
      group = "TCP",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String batchCompletedAckMessage;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "300",
      label = "Read Timeout (seconds)",
      description = "Period of time a connection can be idle. After that time, the connection is closed",
      displayPosition = 300,
      displayMode = DisplayMode.ADVANCED,
      group = "TCP",
      min = 1L,
      max = 3600L
   )
   public int readTimeout;

   public TCPServerSourceConfig() {
      this.netflowOutputValuesMode = NetflowDataParserFactory.DEFAULT_OUTPUT_VALUES_MODE;
      this.maxTemplateCacheSize = NetflowDataParserFactory.DEFAULT_MAX_TEMPLATE_CACHE_SIZE;
      this.templateCacheTimeoutMs = NetflowDataParserFactory.DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS;
      this.maxMessageSize = 4096;
      this.ackMessageCharset = "UTF-8";
      this.timeZoneID = "UTC";
   }
}
