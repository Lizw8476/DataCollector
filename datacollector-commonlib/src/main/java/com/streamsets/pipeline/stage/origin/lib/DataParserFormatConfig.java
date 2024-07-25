package com.streamsets.pipeline.stage.origin.lib;

import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.config.AvroSchemaLookupMode;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.Compression;
import com.streamsets.pipeline.config.CompressionChooserValues;
import com.streamsets.pipeline.config.CompressionLibrary;
import com.streamsets.pipeline.config.CompressionLibraryChooserValues;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvHeaderChooserValues;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.config.CsvModeChooserValues;
import com.streamsets.pipeline.config.CsvParser;
import com.streamsets.pipeline.config.CsvParserChooserValues;
import com.streamsets.pipeline.config.CsvRecordType;
import com.streamsets.pipeline.config.CsvRecordTypeChooserValues;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.DatagramMode;
import com.streamsets.pipeline.config.DatagramModeChooserValues;
import com.streamsets.pipeline.config.ExcelHeader;
import com.streamsets.pipeline.config.ExcelHeaderChooserValues;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.config.JsonModeChooserValues;
import com.streamsets.pipeline.config.LogMode;
import com.streamsets.pipeline.config.LogModeChooserValues;
import com.streamsets.pipeline.config.OnParseError;
import com.streamsets.pipeline.config.OnParseErrorChooserValues;
import com.streamsets.pipeline.config.OriginAvroSchemaLookupModeChooserValues;
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.config.OriginAvroSchemaSourceChooserValues;
import com.streamsets.pipeline.lib.el.DataUnitsEL;
import com.streamsets.pipeline.lib.kafka.connection.SchemaRegistrySecurityConfig;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.DataParserFormat;
import com.streamsets.pipeline.lib.parser.log.LogDataFormatValidator;
import com.streamsets.pipeline.lib.parser.log.RegExConfig;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesModeChooserValues;
import com.streamsets.pipeline.lib.xml.xpath.XPathValidatorUtil;
import com.streamsets.pipeline.stage.common.DataFormatConfig;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import java.io.File;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataParserFormatConfig implements DataFormatConfig {
   private static final Logger LOG = LoggerFactory.getLogger(DataParserFormat.class);
   private static final String DEFAULT_REGEX = "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)";
   private static final String DEFAULT_APACHE_CUSTOM_LOG_FORMAT = "%h %l %u %t \"%r\" %>s %b";
   private static final String DEFAULT_GROK_PATTERN = "%{COMMONAPACHELOG}";
   private static final String DEFAULT_LOG4J_CUSTOM_FORMAT = "%r [%t] %-5p %c %x - %m%n";
   private LogDataFormatValidator logDataFormatValidator;
   protected DataParserFactory parserFactory;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Compression Format",
      description = "Compression formats bzip2, DEFLATE, gz, lzma, lz4 (framed), Pack200, Snappy (Airlift Snappy), Snappy (framed), xz, Z, zstd. Archive formats 7z, ar, arj, cpio, dump, tar and zip are supported.",
      defaultValue = "NONE",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "XML", "SDC_JSON", "LOG", "BINARY", "PROTOBUF"},
      displayPosition = 597,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(CompressionChooserValues.class)
   public Compression compression;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Compression Library",
      description = "Compression library used to compress the files or archives. If a particular library is selected, all the files or archives will be decompressed with this library. The libraries listed are not detected properly with the 'Detect for each file or archive' option.",
      defaultValue = "AUTODETECT",
      dependsOn = "compression",
      triggeredByValue = {"COMPRESSED_ARCHIVE", "COMPRESSED_FILE"},
      displayPosition = 598,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(CompressionLibraryChooserValues.class)
   public CompressionLibrary compressionLibrary;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "File Name Pattern within Compressed Directory",
      description = "A glob pattern that defines the pattern of the file names within the compressed directory.",
      defaultValue = "*",
      displayPosition = 599,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "compression",
      triggeredByValue = {"ARCHIVE", "COMPRESSED_ARCHIVE"}
   )
   public String filePatternInArchive;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      displayPosition = 999,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "XML", "LOG", "DATAGRAM"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String charset;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Ignore Control Characters",
      description = "Use only if required as it impacts reading performance",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "XML", "LOG", "DATAGRAM"},
      displayPosition = 1000,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean removeCtrlChars;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1024",
      label = "Max Line Length",
      description = "Longer lines are truncated",
      displayPosition = 640,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT"},
      min = 1L,
      max = 2147483647L
   )
   public int textMaxLineLen;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Custom Delimiter",
      description = "Use custom delimiters to create records",
      displayPosition = 642,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT"}
   )
   public boolean useCustomDelimiter;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "\\r\\n",
      label = "Custom Delimiter",
      description = "One or more characters. Leading and trailing spaces are stripped.",
      displayPosition = 644,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "useCustomDelimiter",
      triggeredByValue = {"true"}
   )
   public String customDelimiter;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "\r\n",
      label = "Include Custom Delimiter",
      description = "Include custom delimiters in the data",
      displayPosition = 646,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "useCustomDelimiter",
      triggeredByValue = {"true"}
   )
   public boolean includeCustomDelimiterInTheText;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MULTIPLE_OBJECTS",
      label = "JSON Content",
      description = "",
      displayPosition = 350,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"JSON"}
   )
   @ValueChooserModel(JsonModeChooserValues.class)
   public JsonMode jsonContent;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "4096",
      label = "Max Object Length (chars)",
      description = "Larger objects are not processed",
      displayPosition = 660,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"JSON"},
      min = 1L,
      max = 2147483647L
   )
   public int jsonMaxObjectLen;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NO_HEADER",
      label = "Header Line",
      description = "",
      displayPosition = 400,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   @ValueChooserModel(CsvHeaderChooserValues.class)
   public CsvHeader csvHeader;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CSV",
      label = "Delimiter Format Type",
      description = "",
      displayPosition = 405,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"LEGACY_PARSER"}
   )
   @ValueChooserModel(CsvModeChooserValues.class)
   public CsvMode csvFileFormat;
   @ConfigDef(
      required = false,
      type = Type.CHARACTER,
      defaultValue = "|",
      label = "Delimiter Character",
      displayPosition = 510,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM"}
   )
   public char csvCustomDelimiter;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "||",
      label = "Multi Character Field Delimiter",
      description = "Delimiter between fields in multi-character delimited mode.",
      displayPosition = 515,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"MULTI_CHARACTER"}
   )
   public String multiCharacterFieldDelimiter;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${str:unescapeJava('\\\\n')}",
      label = "Multi Character Line Delimiter",
      description = "Delimiter between lines (i.e. different records) in multi-character delimited mode.",
      displayPosition = 520,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"MULTI_CHARACTER"}
   )
   public String multiCharacterLineDelimiter;
   @ConfigDef(
      required = false,
      type = Type.CHARACTER,
      defaultValue = "\\",
      label = "Escape Character",
      description = "Character used to escape quote and delimiter characters. To disable select Other and enter \\u0000 (unicode codepoint for the NULL character).",
      displayPosition = 525,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM", "MULTI_CHARACTER"}
   )
   public char csvCustomEscape;
   @ConfigDef(
      required = false,
      type = Type.CHARACTER,
      defaultValue = "\"",
      label = "Quote Character",
      description = "Character used to quote string fields. To disable select Other and enter \\u0000 (unicode codepoint for the NULL character).",
      displayPosition = 530,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM", "MULTI_CHARACTER"}
   )
   public char csvCustomQuote;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = ",",
      label = "Field Separator",
      description = "Separator between fields - can be one or more characters.",
      displayPosition = 540,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public String csvUnivocityFieldSeparator;
   @ConfigDef(
      required = false,
      type = Type.CHARACTER,
      defaultValue = "\\",
      label = "Escape Character",
      description = "Character used to escape quote and delimiter characters.",
      displayPosition = 550,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public char csvUnivocityEscape;
   @ConfigDef(
      required = false,
      type = Type.CHARACTER,
      defaultValue = "\"",
      label = "Quote Character",
      description = "Character used to quote string fields.",
      displayPosition = 555,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public char csvUnivocityQuote;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${str:unescapeJava('\\\\n')}",
      label = "Line Separator",
      description = "One or two characters separating individual records.",
      displayPosition = 545,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public String csvUnivocityLineSeparator;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Allow Comments",
      displayPosition = 570,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public boolean csvUnivocityAllowComments;
   @ConfigDef(
      required = true,
      type = Type.CHARACTER,
      defaultValue = "#",
      label = "Comment Character",
      displayPosition = 575,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvUnivocityAllowComments",
      triggeredByValue = {"true"}
   )
   public char csvUnivocityCommentMarker;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable comments",
      displayPosition = 570,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM"}
   )
   public boolean csvEnableComments;
   @ConfigDef(
      required = true,
      type = Type.CHARACTER,
      defaultValue = "#",
      label = "Comment marker",
      displayPosition = 575,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvEnableComments",
      triggeredByValue = {"true"}
   )
   public char csvCommentMarker;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Lines to Skip",
      description = "Number of lines to skip before reading",
      displayPosition = 580,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"},
      min = 0L
   )
   public int csvSkipStartLines;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LEGACY_PARSER",
      label = "CSV Parser",
      description = "CSV parser to use. In new pipelines, use the default Univocity parser for better performance",
      displayPosition = 600,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   @ValueChooserModel(CsvParserChooserValues.class)
   public CsvParser csvParser;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Allow Extra Columns",
      description = "Allows processing rows with more fields than the header. When not enabled, the rows are sent to error",
      displayPosition = 605,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"DELIMITED"}
), @Dependency(
   configName = "csvHeader",
   triggeredByValues = {"WITH_HEADER"}
)}
   )
   public boolean csvAllowExtraColumns;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "_extra_",
      label = "Extra Column Prefix",
      description = "Each extra column is labeled with this prefix followed by an integer",
      displayPosition = 610,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"DELIMITED"}
), @Dependency(
   configName = "csvAllowExtraColumns",
   triggeredByValues = {"true"}
)}
   )
   public String csvExtraColumnPrefix;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1024",
      label = "Max Record Length (chars)",
      description = "Larger objects are not processed",
      displayPosition = 615,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"LEGACY_PARSER"},
      min = 1L,
      max = 2147483647L
   )
   public int csvMaxObjectLen;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Columns",
      description = "Maximal number of columns to parse per line.",
      displayPosition = 620,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public int csvUnivocityMaxColumns;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Characters Per Column",
      description = "Maximal number of character that will be read per single column.",
      displayPosition = 625,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public int csvUnivocityMaxCharsPerColumn;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Skip Empty Lines",
      displayPosition = 630,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvParser",
      triggeredByValue = {"UNIVOCITY"}
   )
   public boolean csvUnivocitySkipEmptyLines;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore empty lines",
      displayPosition = 650,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "csvFileFormat",
   triggeredByValues = {"CUSTOM"}
)}
   )
   public boolean csvIgnoreEmptyLines;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LIST_MAP",
      label = "Root Field Type",
      description = "",
      displayPosition = 655,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   @ValueChooserModel(CsvRecordTypeChooserValues.class)
   public CsvRecordType csvRecordType;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Parse NULLs",
      description = "When checked, configured string constant will be converted into NULL field.",
      displayPosition = 665,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   public boolean parseNull;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "\\\\N",
      label = "NULL constant",
      description = "String constant that should be converted to a NULL rather then passed as it is.",
      displayPosition = 670,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "parseNull",
      triggeredByValue = {"true"}
   )
   public String nullConstant;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Delimiter Element",
      defaultValue = "",
      description = "XML element that acts as a record delimiter.  This may be an element name, with elements having that local name directly under the root as records.  Or, it can be a simplified XPath expression (see docs), with elements matching the XPath expression as records.  Leaving it blank will treat the whole XML document as one record.",
      displayPosition = 540,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"XML"}
   )
   public String xmlRecordElement;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Preserve Root Element",
      defaultValue = "true",
      description = "Include the root element in the output records. The root element is the last element defined in the record element delimiter or is the root element of the XML document when no delimiter is defined",
      displayPosition = 641,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"XML"}
   )
   public boolean preserveRootElement;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include Field XPaths",
      defaultValue = "false",
      description = "Include XPath expressions that indicate the path to the input node that was parsed to create each field.  If enabled, each field will receive an attribute named \"xpath\" whose value is the XPath expression.  Any namespace prefixes will be mapped to the full URI via new xmlns:* attributes in the record header.",
      displayPosition = 642,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"XML"}
   )
   public boolean includeFieldXpathAttributes;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Namespaces",
      description = "Namespace context to use if the delimiter is an XPath expression.  This should map namespace prefixes to URIs.  Any namespace prefix that is used in the record separator expression must be defined here.",
      defaultValue = "{}",
      displayPosition = 645,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"XML"}
   )
   public Map<String, String> xPathNamespaceContext;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Output Field Attributes",
      description = "Generate field attributes in output record for XML namespace declarations, and XML attributes.  Without this option, they will continue to be output as individual fields (separate from the element value).",
      defaultValue = "false",
      displayPosition = 648,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"XML"}
   )
   public boolean outputFieldAttributes;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "4096",
      label = "Max Record Length (chars)",
      description = "Larger records are not processed",
      displayPosition = 650,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"XML"},
      min = 1L,
      max = 2147483647L
   )
   public int xmlMaxObjectLen;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "COMMON_LOG_FORMAT",
      label = "Log Format",
      description = "",
      displayPosition = 460,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"LOG"}
   )
   @ValueChooserModel(LogModeChooserValues.class)
   public LogMode logMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1024",
      label = "Max Line Length",
      description = "Longer lines are truncated",
      displayPosition = 670,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"LOG"},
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
      displayPosition = 680,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"LOG"}
   )
   public boolean retainOriginalLine;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "%h %l %u %t \"%r\" %>s %b",
      label = "Custom Log Format",
      description = "",
      displayPosition = 490,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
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
      displayPosition = 500,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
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
      displayPosition = 510,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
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
      displayPosition = 520,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "logMode",
      triggeredByValue = {"GROK"},
      mode = Mode.PLAIN_TEXT
   )
   public String grokPatternDefinition;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "%{COMMONAPACHELOG}",
      label = "Grok Pattern",
      description = "The grok pattern which is used to parse the log line",
      displayPosition = 530,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "logMode",
      triggeredByValue = {"GROK"}
   )
   public String grokPattern;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ERROR",
      label = "On Parse Error",
      description = "",
      displayPosition = 640,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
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
      displayPosition = 650,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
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
      displayPosition = 560,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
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
      displayPosition = 570,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "enableLog4jCustomLogFormat",
      triggeredByValue = {"true"}
   )
   public String log4jCustomLogFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Avro Schema Location",
      description = "Where to load the Avro Schema from.",
      displayPosition = 400,
      displayMode = DisplayMode.BASIC,
      dependsOn = "dataFormat^",
      triggeredByValue = {"AVRO"},
      group = "#0"
   )
   @ValueChooserModel(OriginAvroSchemaSourceChooserValues.class)
   public OriginAvroSchemaSource avroSchemaSource;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Avro Schema",
      description = "Overrides the schema included in the data (if any). Optionally use the runtime:loadResource function to use a schema stored in a file.",
      displayPosition = 410,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INLINE"}
)},
      mode = Mode.JSON
   )
   public String avroSchema;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Schema Registry URLs",
      description = "List of Confluent Schema Registry URLs",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"REGISTRY"}
)},
      displayPosition = 420,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public List schemaRegistryUrls;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"REGISTRY"}
)}
   )
   public SchemaRegistrySecurityConfig schemaRegistrySecurityConfig;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Basic Auth User Info",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"REGISTRY"}
)},
      displayPosition = 429,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue basicAuth;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Lookup Schema By",
      description = "Whether to look up the Avro Schema by ID or fetch the latest schema for a Subject.",
      defaultValue = "SUBJECT",
      dependsOn = "avroSchemaSource",
      triggeredByValue = {"REGISTRY"},
      displayPosition = 430,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(OriginAvroSchemaLookupModeChooserValues.class)
   public AvroSchemaLookupMode schemaLookupMode;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Schema Subject",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"REGISTRY"}
), @Dependency(
   configName = "schemaLookupMode",
   triggeredByValues = {"SUBJECT"}
)},
      displayPosition = 440,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String subject;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Schema ID",
      min = 1L,
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"REGISTRY"}
), @Dependency(
   configName = "schemaLookupMode",
   triggeredByValues = {"ID"}
)},
      displayPosition = 450,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public int schemaId;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Skip Union Indexes",
      defaultValue = "false",
      description = "When checked generated records will not contain header attributes identifying which part of a union was used to read data in. Data Collector does not use the header attributes directly, thus this can be selected safely unless the pipeline explicitly depends on them.",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO", "PARQUET"}
)},
      displayPosition = 460,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean avroSkipUnionIndex;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Protobuf Descriptor File",
      description = "Protobuf Descriptor File (.desc) path relative to SDC resources directory",
      displayPosition = 600,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"PROTOBUF"}
   )
   public String protoDescriptorFile;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      description = "Fully Qualified Message Type name. Use format <packageName>.<messageTypeName>",
      label = "Message Type",
      displayPosition = 610,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"PROTOBUF"}
   )
   public String messageType;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Delimited Messages",
      description = "Should be checked when the input data is prepended with the message size. When unchecked only a single message can be present in the source file/Kafka message, etc.",
      displayPosition = 520,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"PROTOBUF"}
   )
   public boolean isDelimited;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1024",
      label = "Max Data Size (bytes)",
      description = "Larger objects are not processed",
      displayPosition = 700,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"BINARY"},
      min = 1L,
      max = 2147483647L
   )
   public int binaryMaxObjectLen;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Datagram Packet Format",
      defaultValue = "SYSLOG",
      group = "#0",
      displayPosition = 800,
      displayMode = DisplayMode.BASIC,
      dependsOn = "dataFormat^",
      triggeredByValue = {"DATAGRAM"}
   )
   @ValueChooserModel(DatagramModeChooserValues.class)
   public DatagramMode datagramMode;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "TypesDB File Path",
      description = "User-specified TypesDB file. Overrides the included version.",
      displayPosition = 820,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"COLLECTD"}
   )
   public String typesDbPath;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Convert Hi-Res Time & Interval",
      description = "Converts high resolution time format interval and timestamp to unix time in (ms).",
      displayPosition = 830,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"COLLECTD"}
   )
   public boolean convertTime;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Exclude Interval",
      description = "Excludes the interval field from output records.",
      displayPosition = 840,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"COLLECTD"}
   )
   public boolean excludeInterval;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Auth File",
      description = "",
      displayPosition = 850,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"COLLECTD"}
   )
   public String authFilePath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "RAW_AND_INTERPRETED",
      label = "Record Generation Mode",
      description = "Determines the data that is included in the record generated from a flow. Only applies to NetFlow 9.",
      displayPosition = 870,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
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
      displayPosition = 880,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"NETFLOW"}
   )
   public int maxTemplateCacheSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Template Cache Timeout (ms)",
      description = "Controls the maximum length of time flow templates are cached, after last being used to parse a data flow. Leave as -1 for unlimited (never expires). Only applies to NetFlow 9.",
      displayPosition = 890,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"NETFLOW"}
   )
   public int templateCacheTimeoutMs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "RAW_AND_INTERPRETED",
      label = "Record Generation Mode",
      description = "Determines the data that is included in the record generated from a flow. Only applies to NetFlow 9.",
      displayPosition = 870,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"NETFLOW"}
   )
   @ValueChooserModel(OutputValuesModeChooserValues.class)
   public OutputValuesMode netflowOutputValuesModeDatagram;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Max Templates in Cache",
      description = "Controls the maximum number of templates to cache from all sources. Additional templates received when this limit is reached cause the eviction of existing templates, least recently used first. Leave as -1 for unlimited. Only applies to NetFlow 9.",
      displayPosition = 880,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"NETFLOW"}
   )
   public int maxTemplateCacheSizeDatagram;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Template Cache Timeout (ms)",
      description = "Controls the maximum length of time flow templates are cached, after last being used to parse a data flow. Leave as -1 for unlimited (never expires). Only applies to NetFlow 9.",
      displayPosition = 890,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "datagramMode",
      triggeredByValue = {"NETFLOW"}
   )
   public int templateCacheTimeoutMsDatagram;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "8192",
      label = "Buffer Size (bytes)",
      description = "Size of the Buffer used to copy the file.",
      displayPosition = 900,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"WHOLE_FILE"},
      min = 1L,
      max = 2147483647L
   )
   public int wholeFileMaxObjectLen;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "-1",
      label = "Rate per second",
      description = "Rate / sec to manipulate bandwidth requirements for File Transfer. Use <= 0 to opt out. Default unit is B/sec",
      displayPosition = 920,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"WHOLE_FILE"},
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String rateLimit;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Verify Checksum",
      description = "When checked verifies the checksum of the stream during read.",
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"WHOLE_FILE"}
   )
   public boolean verifyChecksum;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Excel Header Option",
      description = "Excel headers",
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"EXCEL"}
   )
   @ValueChooserModel(ExcelHeaderChooserValues.class)
   public ExcelHeader excelHeader;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Skip Cells With No Header",
      description = "If checked, cells that have no associated header value will be skipped.",
      displayPosition = 1001,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "excelHeader",
      triggeredByValue = {"WITH_HEADER"}
   )
   public boolean excelSkipCellsWithNoHeader;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include Cells With Empty Value",
      description = "If checked, cells that have empty value will be included.",
      displayPosition = 1005,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"EXCEL"}
   )
   public boolean excelIncludeCellsWithEmptyValue;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Read All Sheets",
      description = "Specifies whether all sheets from the document should be read.",
      displayPosition = 1020,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"EXCEL"}
   )
   public boolean excelReadAllSheets;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Import Sheets",
      description = "Names of the sheets that should be imported. Other sheets will be ignored.",
      displayPosition = 1030,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "excelReadAllSheets",
      triggeredByValue = {"false"}
   )
   public List excelSheetNames;
   public int stringBuilderPoolSize;

   public DataParserFormatConfig() {
      this.compression = Compression.NONE;
      this.compressionLibrary = CompressionLibrary.AUTODETECT;
      this.filePatternInArchive = "*";
      this.charset = "UTF-8";
      this.removeCtrlChars = false;
      this.textMaxLineLen = 1024;
      this.useCustomDelimiter = false;
      this.customDelimiter = "\\r\\n";
      this.includeCustomDelimiterInTheText = false;
      this.jsonContent = JsonMode.MULTIPLE_OBJECTS;
      this.jsonMaxObjectLen = 4096;
      this.csvHeader = CsvHeader.NO_HEADER;
      this.csvFileFormat = CsvMode.CSV;
      this.csvCustomDelimiter = '|';
      this.multiCharacterFieldDelimiter = "||";
      this.multiCharacterLineDelimiter = String.format("${str:unescapeJava('%s')}", "${str:unescapeJava('\\\\n')}");
      this.csvCustomEscape = '\\';
      this.csvCustomQuote = '"';
      this.csvUnivocityFieldSeparator = ",";
      this.csvUnivocityEscape = '\\';
      this.csvUnivocityQuote = '"';
      this.csvUnivocityLineSeparator = "${str:unescapeJava('\\\\n')}";
      this.csvUnivocityAllowComments = false;
      this.csvUnivocityCommentMarker = '#';
      this.csvEnableComments = false;
      this.csvParser = CsvParser.LEGACY_PARSER;
      this.csvAllowExtraColumns = false;
      this.csvExtraColumnPrefix = "_extra_";
      this.csvMaxObjectLen = 1024;
      this.csvUnivocityMaxColumns = 1000;
      this.csvUnivocityMaxCharsPerColumn = 1000;
      this.csvUnivocitySkipEmptyLines = true;
      this.csvIgnoreEmptyLines = true;
      this.csvRecordType = CsvRecordType.LIST_MAP;
      this.xmlRecordElement = "";
      this.preserveRootElement = true;
      this.includeFieldXpathAttributes = false;
      this.xPathNamespaceContext = new HashMap();
      this.outputFieldAttributes = false;
      this.xmlMaxObjectLen = 4096;
      this.logMode = LogMode.COMMON_LOG_FORMAT;
      this.logMaxObjectLen = 1024;
      this.retainOriginalLine = false;
      this.customLogFormat = "%h %l %u %t \"%r\" %>s %b";
      this.regex = "^(\\S+) (\\S+) (\\S+) \\[([\\w:/]+\\s[+\\-]\\d{4})\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+)";
      this.fieldPathsToGroupName = new ArrayList();
      this.grokPatternDefinition = "";
      this.grokPattern = "%{COMMONAPACHELOG}";
      this.onParseError = OnParseError.ERROR;
      this.maxStackTraceLines = 50;
      this.enableLog4jCustomLogFormat = false;
      this.log4jCustomLogFormat = "%r [%t] %-5p %c %x - %m%n";
      this.schemaRegistryUrls = new ArrayList();
      this.basicAuth = () -> {
         return "";
      };
      this.schemaLookupMode = AvroSchemaLookupMode.AUTO;
      this.avroSkipUnionIndex = false;
      this.protoDescriptorFile = "";
      this.messageType = "";
      this.isDelimited = true;
      this.netflowOutputValuesMode = NetflowDataParserFactory.DEFAULT_OUTPUT_VALUES_MODE;
      this.maxTemplateCacheSize = NetflowDataParserFactory.DEFAULT_MAX_TEMPLATE_CACHE_SIZE;
      this.templateCacheTimeoutMs = NetflowDataParserFactory.DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS;
      this.netflowOutputValuesModeDatagram = NetflowDataParserFactory.DEFAULT_OUTPUT_VALUES_MODE;
      this.maxTemplateCacheSizeDatagram = NetflowDataParserFactory.DEFAULT_MAX_TEMPLATE_CACHE_SIZE;
      this.templateCacheTimeoutMsDatagram = NetflowDataParserFactory.DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS;
      this.wholeFileMaxObjectLen = 8192;
      this.rateLimit = "-1";
      this.verifyChecksum = false;
      this.excelSkipCellsWithNoHeader = false;
      this.excelIncludeCellsWithEmptyValue = false;
      this.excelReadAllSheets = true;
      this.excelSheetNames = Collections.emptyList();
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, List issues) {
      return this.init(context, dataFormat, stageGroup, configPrefix, DataFormatConstants.MAX_OVERRUN_LIMIT, false, issues);
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, boolean multiLines, List issues) {
      return this.init(context, dataFormat, stageGroup, configPrefix, DataFormatConstants.MAX_OVERRUN_LIMIT, multiLines, issues);
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, int overrunLimit, List issues) {
      return this.init(context, dataFormat, stageGroup, configPrefix, overrunLimit, false, issues);
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, int overrunLimit, boolean multiLines, List issues) {
      boolean valid = true;
      if (dataFormat == null) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "dataFormat", DataFormatErrors.DATA_FORMAT_12, new Object[]{dataFormat}));
         return false;
      } else {
         this.stringBuilderPoolSize = context.getConfiguration().get("pipeline.max.runners.count", 50);
         switch (dataFormat) {
            case JSON:
               valid = this.validateJson(context, stageGroup, configPrefix, issues);
               break;
            case TEXT:
               valid = this.validateText(context, stageGroup, configPrefix, issues);
               break;
            case DELIMITED:
               valid = this.validateDelimited(context, stageGroup, configPrefix, issues);
               break;
            case XML:
               valid = this.validateXml(context, stageGroup, configPrefix, issues);
               break;
            case LOG:
               this.validateLogFormat(context, stageGroup, configPrefix, issues);
               break;
            case PROTOBUF:
               this.validateProtobuf(context, stageGroup, configPrefix, issues);
               break;
            case DATAGRAM:
               if (this.datagramMode == DatagramMode.COLLECTD) {
                  this.checkCollectdParserConfigs(context, stageGroup, configPrefix, issues);
               } else if (this.datagramMode == DatagramMode.NETFLOW) {
                  NetflowDataParserFactory.validateConfigs(context, issues, stageGroup, configPrefix + ".", this.maxTemplateCacheSizeDatagram, this.templateCacheTimeoutMsDatagram, "maxTemplateCacheSizeDatagram", "templateCacheTimeoutMsDatagram");
               }
               break;
            case WHOLE_FILE:
               valid = this.validateWholeFile(context, stageGroup, configPrefix, issues);
               break;
            case NETFLOW:
               NetflowDataParserFactory.validateConfigs(context, issues, stageGroup, configPrefix + ".", this.maxTemplateCacheSize, this.templateCacheTimeoutMs);
               break;
            case EXCEL:
               valid = this.validateWorkbook(context, stageGroup, configPrefix, issues);
            case SDC_JSON:
            case BINARY:
            case AVRO:
            case SYSLOG:
            case PARQUET:
               break;
            default:
               issues.add(context.createConfigIssue(stageGroup, configPrefix + "dataFormat", DataFormatErrors.DATA_FORMAT_04, new Object[]{dataFormat}));
               valid = false;
         }

         valid &= this.validateDataParser(context, dataFormat, stageGroup, configPrefix, overrunLimit, multiLines, issues);
         return valid;
      }
   }

   private boolean validateWorkbook(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      boolean valid = true;
      if (this.excelHeader == null) {
         valid = false;
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "excelHeader", DataFormatErrors.DATA_FORMAT_200, new Object[0]));
      }

      return valid;
   }

   private boolean validateJson(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      boolean valid = true;
      if (this.jsonMaxObjectLen < 1) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "jsonMaxObjectLen", DataFormatErrors.DATA_FORMAT_01, new Object[0]));
         valid = false;
      }

      return valid;
   }

   private boolean validateText(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      boolean valid = true;
      if (this.textMaxLineLen < 1) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "textMaxLineLen", DataFormatErrors.DATA_FORMAT_01, new Object[0]));
         valid = false;
      }

      if (this.useCustomDelimiter && this.customDelimiter.isEmpty()) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "customDelimiter", DataFormatErrors.DATA_FORMAT_200, new Object[0]));
         valid = false;
      }

      return valid;
   }

   private boolean validateDelimited(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      boolean valid = true;
      if (this.csvParser == CsvParser.UNIVOCITY && this.csvUnivocityLineSeparator.length() > 2) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "csvUnivocityLineSeparator", DataFormatErrors.DATA_FORMAT_500, new Object[]{this.csvUnivocityLineSeparator, this.csvUnivocityLineSeparator.length()}));
         valid = false;
      }

      if (this.csvMaxObjectLen < 1) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "csvMaxObjectLen", DataFormatErrors.DATA_FORMAT_01, new Object[0]));
         valid = false;
      }

      return valid;
   }

   private boolean validateXml(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      boolean valid = true;
      if (this.xmlMaxObjectLen < 1) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "xmlMaxObjectLen", DataFormatErrors.DATA_FORMAT_01, new Object[0]));
         valid = false;
      }

      if (this.xmlRecordElement != null && !this.xmlRecordElement.isEmpty()) {
         String invalidXPathError = XPathValidatorUtil.getXPathValidationError(this.xmlRecordElement);
         if (!Strings.isNullOrEmpty(invalidXPathError)) {
            issues.add(context.createConfigIssue(stageGroup, configPrefix + "xmlRecordElement", DataFormatErrors.DATA_FORMAT_03, new Object[]{this.xmlRecordElement, invalidXPathError}));
            valid = false;
         }
      }

      return valid;
   }

   private boolean validateWholeFile(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      boolean valid = true;
      if (this.wholeFileMaxObjectLen < 1) {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "wholeFileMaxObjectLen", DataFormatErrors.DATA_FORMAT_01, new Object[0]));
         valid = false;
      }

      return valid;
   }

   private void validateProtobuf(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      if (this.protoDescriptorFile != null && !this.protoDescriptorFile.isEmpty()) {
         File file = new File(context.getResourcesDirectory(), this.protoDescriptorFile);
         if (!file.exists()) {
            issues.add(context.createConfigIssue(stageGroup, configPrefix + "protoDescriptorFile", DataFormatErrors.DATA_FORMAT_09, new Object[]{file.getAbsolutePath()}));
         }

         if (this.messageType == null || this.messageType.isEmpty()) {
            issues.add(context.createConfigIssue(stageGroup, configPrefix + "messageType", DataFormatErrors.DATA_FORMAT_08, new Object[0]));
         }
      } else {
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "protoDescriptorFile", DataFormatErrors.DATA_FORMAT_07, new Object[0]));
      }

   }

   private void validateLogFormat(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      this.logDataFormatValidator = new LogDataFormatValidator(this.logMode, this.logMaxObjectLen, this.retainOriginalLine, this.customLogFormat, this.regex, this.grokPatternDefinition, Arrays.asList(this.grokPattern), this.enableLog4jCustomLogFormat, this.log4jCustomLogFormat, this.onParseError, this.maxStackTraceLines, stageGroup, getFieldPathToGroupMap(this.fieldPathsToGroupName));
      this.logDataFormatValidator.validateLogFormatConfig(context, configPrefix, issues);
   }

   void checkCollectdParserConfigs(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, List issues) {
      File authFile;
      if (null != this.typesDbPath && !this.typesDbPath.isEmpty()) {
         authFile = new File(this.typesDbPath);
         if (!authFile.canRead() || !authFile.isFile()) {
            issues.add(context.createConfigIssue(stageGroup, configPrefix + "typesDbPath", DataFormatErrors.DATA_FORMAT_400, new Object[]{this.typesDbPath}));
         }
      }

      if (null != this.authFilePath && !this.authFilePath.isEmpty()) {
         authFile = new File(this.authFilePath);
         if (!authFile.canRead() || !authFile.isFile()) {
            issues.add(context.createConfigIssue(stageGroup, configPrefix + "authFilePath", DataFormatErrors.DATA_FORMAT_401, new Object[]{this.authFilePath}));
         }
      }

   }

   private boolean validateDataParser(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String stageGroup, String configPrefix, int overrunLimit, boolean multiLines, List issues) {
      DataParserFactoryBuilder builder = new DataParserFactoryBuilder(context, dataFormat.getParserFormat());
      boolean valid = this.isValid(context, stageGroup, configPrefix, overrunLimit, issues, builder);
      switch (dataFormat) {
         case JSON:
            ((DataParserFactoryBuilder)builder.setMaxDataLen(this.jsonMaxObjectLen)).setMode(this.jsonContent);
            break;
         case TEXT:
            this.buildTextParser(builder, multiLines);
            break;
         case DELIMITED:
            this.buildDelimitedParser(builder);
            break;
         case XML:
            ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(this.xmlMaxObjectLen)).setConfig("xml.record.element", this.xmlRecordElement)).setConfig("xml.include.fieldxpaths", this.includeFieldXpathAttributes)).setConfig("xml.record.element.xPathNamespaces", this.xPathNamespaceContext)).setConfig("xml.useFieldAttributes", this.outputFieldAttributes)).setConfig("xml.preserveRootElement", this.preserveRootElement);
            break;
         case LOG:
            this.buildLogParser(builder, multiLines);
            break;
         case PROTOBUF:
            this.buildProtobufParser(builder);
            break;
         case DATAGRAM:
            this.buildDatagramParser(builder);
            break;
         case WHOLE_FILE:
            builder.setCompression(Compression.NONE);
            builder.setMaxDataLen(this.wholeFileMaxObjectLen);
            break;
         case NETFLOW:
            this.buildNetflowParser(builder);
            break;
         case EXCEL:
            this.buildWorkbookParser(builder);
            break;
         case SDC_JSON:
            builder.setMaxDataLen(-1);
            break;
         case BINARY:
            builder.setMaxDataLen(this.binaryMaxObjectLen);
            break;
         case AVRO:
            this.buildAvroParser(builder);
            break;
         case SYSLOG:
            this.buildSyslogParser(builder);
            break;
         case PARQUET:
            builder.setMaxDataLen(-1);
            builder.setConfig("parquet.skipAvroIndexes", this.avroSkipUnionIndex);
            break;
         default:
            throw new IllegalStateException("Unexpected data format" + dataFormat);
      }

      try {
         this.parserFactory = builder.build();
      } catch (Exception var11) {
         LOG.error("Can't create parserFactory", var11);
         issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_06, new Object[]{var11.toString(), var11}));
         valid = false;
      }

      return valid;
   }

   protected boolean isValid(ProtoConfigurableEntity.Context context, String stageGroup, String configPrefix, int overrunLimit, List issues, DataParserFactoryBuilder builder) {
      boolean valid = true;

      Charset fileCharset;
      try {
         fileCharset = Charset.forName(this.charset);
      } catch (UnsupportedCharsetException var10) {
         fileCharset = StandardCharsets.UTF_8;
         issues.add(context.createConfigIssue(stageGroup, configPrefix + "charset", DataFormatErrors.DATA_FORMAT_05, new Object[]{this.charset}));
         valid = false;
      }

      builder.setCharset(fileCharset);
      builder.setOverRunLimit(overrunLimit);
      builder.setRemoveCtrlChars(this.removeCtrlChars);
      builder.setCompression(this.compression);
      builder.setCompressionLibrary(this.compressionLibrary);
      builder.setFilePatternInArchive(this.filePatternInArchive);
      return valid;
   }

   private void buildAvroParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(-1)).setConfig("avro.schema", this.avroSchema)).setConfig("avro.avroSchemaSource", this.avroSchemaSource)).setConfig("avro.schemaRegistryUrls", this.schemaRegistryUrls)).setConfig("avro.skipAvroIndexes", this.avroSkipUnionIndex)).setConfig("avro.basicAuthUserInfo", this.basicAuth.get());
      if (this.schemaLookupMode == AvroSchemaLookupMode.SUBJECT) {
         builder.setConfig("avro.subject", this.subject);
      } else {
         builder.setConfig("avro.schemaId", this.schemaId);
      }

      if (this.schemaRegistrySecurityConfig != null) {
         ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setConfig("avro.securityOptions", this.schemaRegistrySecurityConfig.securityOption)).setConfig("avro.ssl.truststore.type", this.schemaRegistrySecurityConfig.truststoreType)).setConfig("avro.ssl.truststore.location", this.schemaRegistrySecurityConfig.truststoreFile)).setConfig("avro.ssl.truststore.password", this.schemaRegistrySecurityConfig.truststorePassword.get())).setConfig("avro.ssl.keystore.type", this.schemaRegistrySecurityConfig.keystoreType)).setConfig("avro.ssl.keystore.location", this.schemaRegistrySecurityConfig.keystoreFile)).setConfig("avro.ssl.keystore.password", this.schemaRegistrySecurityConfig.keystorePassword.get());
      }

   }

   private void buildDelimitedParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(this.csvMaxObjectLen)).setMode(this.csvFileFormat)).setMode(this.csvHeader)).setMode(this.csvRecordType)).setConfig("parser", this.csvParser.name())).setConfig("skipStartLines", this.csvSkipStartLines)).setConfig("delimiterChar", this.csvCustomDelimiter)).setConfig("escapeChar", this.csvCustomEscape)).setConfig("quoteChar", this.csvCustomQuote)).setConfig("parseNull", this.parseNull)).setConfig("nullConstant", this.nullConstant)).setConfig("commentAllowed", this.csvEnableComments)).setConfig("commentMarker", this.csvCommentMarker)).setConfig("ignoreEmptyLines", this.csvIgnoreEmptyLines)).setConfig("allowExtraColumns", this.csvAllowExtraColumns)).setConfig("extraColumnPrefix", this.csvExtraColumnPrefix)).setConfig("univocityFieldSeparator", this.csvUnivocityFieldSeparator)).setConfig("univocityQuote", this.csvUnivocityQuote)).setConfig("univocityEscape", this.csvUnivocityEscape)).setConfig("univocityMaxColumns", this.csvUnivocityMaxColumns)).setConfig("univocityMaxCharsPerColumn", this.csvUnivocityMaxCharsPerColumn)).setConfig("univocitySkipEmptyLines", this.csvUnivocitySkipEmptyLines)).setConfig("univocityCommentChar", this.csvUnivocityAllowComments ? this.csvUnivocityCommentMarker : '\u0000')).setConfig("univocityLineSeparator", this.csvUnivocityLineSeparator)).setConfig("multiCharacterFieldDelimiter", this.multiCharacterFieldDelimiter)).setConfig("multiCharacterLineDelimiter", this.multiCharacterLineDelimiter);
   }

   private void buildProtobufParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setConfig("protobuf.proto.descriptor.file", this.protoDescriptorFile)).setConfig("protobuf.message.type", this.messageType)).setConfig("protobuf.delimited", this.isDelimited)).setMaxDataLen(-1);
   }

   void buildDatagramParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setConfig("collectd.convertTime", this.convertTime)).setConfig("collectd.excludeInterval", this.excludeInterval)).setConfig("collectd.authFilePath", this.authFilePath)).setConfig("collectd.typesDbPath", this.typesDbPath)).setConfig("netflow.outputValuesMode", this.netflowOutputValuesModeDatagram)).setConfig("netflow.maxTemplateCacheSize", this.maxTemplateCacheSizeDatagram)).setConfig("netflow.templateCacheTimeoutMs", this.templateCacheTimeoutMsDatagram)).setMode(this.datagramMode)).setMaxDataLen(-1);
   }

   private void buildTextParser(DataParserFactoryBuilder builder, boolean multiLines) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(this.textMaxLineLen)).setStringBuilderPoolSize(this.stringBuilderPoolSize)).setConfig("multiLines", multiLines)).setConfig("useCustomDelimiter", this.useCustomDelimiter)).setConfig("customDelimiter", this.customDelimiter)).setConfig("includeCustomDelimiterInText", this.includeCustomDelimiterInTheText);
   }

   private void buildLogParser(DataParserFactoryBuilder builder, boolean multiLines) {
      ((DataParserFactoryBuilder)builder.setStringBuilderPoolSize(this.stringBuilderPoolSize)).setConfig("multiLines", multiLines);
      this.logDataFormatValidator.populateBuilder(builder);
   }

   private void buildSyslogParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)builder.setMaxDataLen(-1)).setCharset(Charset.forName(this.charset));
   }

   private void buildNetflowParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setMaxDataLen(-1)).setConfig("netflow.outputValuesMode", this.netflowOutputValuesMode)).setConfig("netflow.maxTemplateCacheSize", this.maxTemplateCacheSize)).setConfig("netflow.templateCacheTimeoutMs", this.templateCacheTimeoutMs);
   }

   private void buildWorkbookParser(DataParserFactoryBuilder builder) {
      ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)builder.setConfig("sheets", this.excelReadAllSheets ? Collections.emptyList() : this.excelSheetNames)).setConfig("skipsCellsWithNoHeader", this.excelSkipCellsWithNoHeader)).setConfig("includeCellsWithEmptyValue", this.excelIncludeCellsWithEmptyValue)).setMode(this.excelHeader)).setMaxDataLen(-1);
   }

   public DataParserFactory getParserFactory() {
      return this.parserFactory;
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

   public void checkForInvalidAvroSchemaLookupMode(DataFormat dataFormat, String configBeanPrefix, ProtoConfigurableEntity.Context context, List issues) {
      if (dataFormat == DataFormat.AVRO) {
         if (this.avroSchemaSource == OriginAvroSchemaSource.REGISTRY && this.schemaLookupMode == AvroSchemaLookupMode.AUTO) {
            issues.add(context.createConfigIssue("AVRO", Joiner.on(".").join(configBeanPrefix, "schemaLookupMode", new Object[0]), DataFormatErrors.DATA_FORMAT_11, new Object[0]));
         }

      }
   }
}
