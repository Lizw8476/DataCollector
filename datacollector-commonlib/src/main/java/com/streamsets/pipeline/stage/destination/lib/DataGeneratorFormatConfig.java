package com.streamsets.pipeline.stage.destination.lib;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.config.AvroCompression;
import com.streamsets.pipeline.config.AvroCompressionChooserValues;
import com.streamsets.pipeline.config.AvroSchemaLookupMode;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.ChecksumAlgorithm;
import com.streamsets.pipeline.config.ChecksumAlgorithmChooserValues;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvHeaderChooserValues;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.config.CsvModeChooserValues;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.DestinationAvroSchemaLookupModeChooserValues;
import com.streamsets.pipeline.config.DestinationAvroSchemaSource;
import com.streamsets.pipeline.config.DestinationAvroSchemaSourceChooserValues;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.config.JsonModeChooserValues;
import com.streamsets.pipeline.config.TextFieldMissingAction;
import com.streamsets.pipeline.config.TextFieldMissingActionChooserValues;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.config.WholeFileExistsActionChooserValues;
import com.streamsets.pipeline.lib.el.MathEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import com.streamsets.pipeline.stage.common.DataFormatConfig;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataGeneratorFormatConfig implements DataFormatConfig {
   private static final Logger LOG = LoggerFactory.getLogger(DataGeneratorFormatConfig.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Charset",
      displayPosition = 1000,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED"}
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String charset;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NO_HEADER",
      label = "Header Line",
      displayPosition = 310,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   @ValueChooserModel(CsvHeaderChooserValues.class)
   public CsvHeader csvHeader;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "CSV",
      label = "Delimiter Format",
      displayPosition = 320,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   @ValueChooserModel(CsvModeChooserValues.class)
   public CsvMode csvFileFormat;
   @ConfigDef(
      required = false,
      type = Type.CHARACTER,
      defaultValue = "|",
      label = "Delimiter Character",
      displayPosition = 340,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM"}
   )
   public char csvCustomDelimiter;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${str:unescapeJava('\\\\r\\\\n')}",
      label = "Record Separator String",
      description = "String used to separate records",
      displayPosition = 345,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM"}
   )
   public String csvCustomSeparator;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "||",
      label = "Multi Character Field Delimiter",
      description = "Delimiter between fields in multi-character delimited mode.",
      displayPosition = 340,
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
      displayPosition = 345,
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
      displayPosition = 350,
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
      displayPosition = 360,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM", "MULTI_CHARACTER"}
   )
   public char csvCustomQuote;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "MINIMAL",
      label = "Quote Mode",
      displayPosition = 365,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvFileFormat",
      triggeredByValue = {"CUSTOM", "MULTI_CHARACTER"}
   )
   @ValueChooserModel(DelimitedQuoteModeValueChooser.class)
   public DelimitedQuoteMode csvQuoteMode;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Replace New Line Characters",
      description = "Replaces new lines characters with configured string constant",
      displayPosition = 370,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED"}
   )
   public boolean csvReplaceNewLines;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = " ",
      label = "New Line Character Replacement",
      description = "String that will be used to substitute new line characters. Using empty string will remove the new line characters.",
      displayPosition = 375,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "csvReplaceNewLines",
      triggeredByValue = {"true"}
   )
   public String csvReplaceNewLinesString;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MULTIPLE_OBJECTS",
      label = "JSON Content",
      displayPosition = 370,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"JSON"}
   )
   @ValueChooserModel(JsonModeChooserValues.class)
   public JsonMode jsonMode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/text",
      label = "Text Field Path",
      description = "String field that will be written to the destination",
      displayPosition = 380,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String textFieldPath;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "\\n",
      label = "Record Separator",
      description = "Value to insert in output between records, defaults to newline",
      displayPosition = 385,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT"},
      evaluation = Evaluation.EXPLICIT
   )
   public String textRecordSeparator;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ERROR",
      label = "On Missing Field",
      displayPosition = 387,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"TEXT"}
   )
   @ValueChooserModel(TextFieldMissingActionChooserValues.class)
   public TextFieldMissingAction textFieldMissingAction;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Insert Record Separator If No Text",
      description = "Specifies whether a record separator should be inserted in output even after an empty value (no text in field)",
      displayPosition = 390,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "textFieldMissingAction",
   triggeredByValues = {"IGNORE"}
)}
   )
   public boolean textEmptyLineIfNull;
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
   @ValueChooserModel(DestinationAvroSchemaSourceChooserValues.class)
   public DestinationAvroSchemaSource avroSchemaSource;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Avro Schema",
      description = "Overrides the schema included in the data (if any). Optionally use the runtime:loadResource function to use a schema stored in a file",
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
      type = Type.BOOLEAN,
      label = "Register Schema",
      description = "Register the Avro schema in the Confluent Schema Registry",
      defaultValue = "false",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "avroSchemaSource",
   triggeredByValues = {"INLINE", "HEADER"}
)},
      displayPosition = 420,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean registerSchema;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Schema Registry URLs",
      description = "List of Confluent Schema Registry URLs",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "registerSchema",
   triggeredByValues = {"true"}
)},
      displayPosition = 430,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public List schemaRegistryUrlsForRegistration;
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
      displayPosition = 431,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public List schemaRegistryUrls;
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
      displayPosition = 432,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue basicAuthUserInfo;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Lookup Schema By",
      description = "Whether to look up the Avro Schema by ID or fetch the latest schema for a Subject.",
      defaultValue = "SUBJECT",
      dependsOn = "avroSchemaSource",
      triggeredByValue = {"REGISTRY"},
      displayPosition = 440,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(DestinationAvroSchemaLookupModeChooserValues.class)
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
      displayPosition = 450,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String subject;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Schema Subject",
      description = "If this and Schema Registry URLs are non-empty, will register the supplied schema.",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "registerSchema",
   triggeredByValues = {"true"}
)},
      displayPosition = 451,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String subjectToRegister;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Basic Auth User Info",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "registerSchema",
   triggeredByValues = {"true"}
)},
      displayPosition = 452,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue basicAuthUserInfoForRegistration;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Schema ID",
      min = 1L,
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
), @Dependency(
   configName = "schemaLookupMode",
   triggeredByValues = {"ID"}
)},
      displayPosition = 460,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public int schemaId;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Include Schema",
      description = "Includes the Avro schema in the output",
      displayPosition = 470,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"AVRO"}
)}
   )
   public boolean includeSchema;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NULL",
      label = "Avro Compression Codec",
      displayPosition = 480,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"AVRO"}
   )
   @ValueChooserModel(AvroCompressionChooserValues.class)
   public AvroCompression avroCompression;
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"PARQUET"}
)}
   )
   public ParquetFormatConfig parquetFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Binary Field Path",
      description = "Output field to contain the binary data",
      displayPosition = 420,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"BINARY"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String binaryFieldPath;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Protobuf Descriptor File",
      description = "Protobuf Descriptor File (.desc) path relative to SDC resources directory",
      displayPosition = 430,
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
      displayPosition = 440,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"PROTOBUF"}
   )
   public String messageType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, MathEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "",
      description = "File Name Expression",
      label = "File Name Expression",
      displayPosition = 450,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"WHOLE_FILE"}
   )
   public String fileNameEL;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "File Exists",
      description = "The action to perform when the file already exists.",
      displayPosition = 470,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"WHOLE_FILE"}
   )
   @ValueChooserModel(WholeFileExistsActionChooserValues.class)
   public WholeFileExistsAction wholeFileExistsAction;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Include Checksum in Events",
      description = "Includes checksum information in whole file transfer events.",
      displayPosition = 480,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "dataFormat^",
      triggeredByValue = {"WHOLE_FILE"}
   )
   public boolean includeChecksumInTheEvents;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "MD5",
      label = "Checksum Algorithm",
      description = "The checksum algorithm for calculating checksum for the file.",
      displayPosition = 490,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "includeChecksumInTheEvents",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(ChecksumAlgorithmChooserValues.class)
   public ChecksumAlgorithm checksumAlgorithm;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Pretty Format",
      description = "Format XML with human readable indentation (requires more bytes on output).",
      displayPosition = 500,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"XML"}
)}
   )
   public boolean xmlPrettyPrint;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Validate Schema",
      description = "Validate that resulting record corresponds to given schema(s).",
      displayPosition = 510,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "dataFormat^",
   triggeredByValues = {"XML"}
)}
   )
   public boolean xmlValidateSchema;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "XML Schema",
      description = "XML schema that should be used to validate serialized record.",
      displayPosition = 520,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependencies = {@Dependency(
   configName = "xmlValidateSchema",
   triggeredByValues = {"true"}
)}
   )
   public String xmlSchema;
   public boolean isDelimited;
   public String avroVersion;
   private DataGeneratorFactory dataGeneratorFactory;

   public DataGeneratorFormatConfig() {
      this.csvQuoteMode = DelimitedQuoteMode.MINIMAL;
      this.jsonMode = JsonMode.MULTIPLE_OBJECTS;
      this.textRecordSeparator = "\\n";
      this.schemaRegistryUrlsForRegistration = new ArrayList();
      this.schemaRegistryUrls = new ArrayList();
      this.basicAuthUserInfo = () -> {
         return "";
      };
      this.schemaLookupMode = AvroSchemaLookupMode.SUBJECT;
      this.basicAuthUserInfoForRegistration = () -> {
         return "";
      };
      this.includeSchema = true;
      this.avroCompression = AvroCompression.NULL;
      this.binaryFieldPath = "/";
      this.wholeFileExistsAction = WholeFileExistsAction.TO_ERROR;
      this.includeChecksumInTheEvents = false;
      this.checksumAlgorithm = ChecksumAlgorithm.MD5;
      this.xmlPrettyPrint = true;
      this.xmlValidateSchema = false;
      this.xmlSchema = "";
      this.isDelimited = true;
      this.avroVersion = "";
   }

   public DataGeneratorFactory getDataGeneratorFactory() {
      return this.dataGeneratorFactory;
   }

   public boolean init(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String groupName, String configPrefix, List issues) {
      boolean valid = true;
      switch (dataFormat) {
         case TEXT:
            valid = this.validateTextFormat(context, groupName, configPrefix, issues);
            break;
         case BINARY:
            valid = this.validateBinaryFormat(context, groupName, configPrefix, issues);
         case JSON:
         case DELIMITED:
         case SDC_JSON:
         case AVRO:
         case XML:
         case PARQUET:
            break;
         case PROTOBUF:
            valid = this.validateProtobufFormat(context, groupName, configPrefix, issues);
            break;
         case WHOLE_FILE:
            valid = this.validateWholeFileFormat(context, groupName, configPrefix, issues);
            break;
         default:
            issues.add(context.createConfigIssue(groupName, configPrefix, DataFormatErrors.DATA_FORMAT_04, new Object[]{dataFormat}));
            valid = false;
      }

      valid &= this.validateDataGenerator(context, dataFormat, groupName, configPrefix, issues);
      return valid;
   }

   public boolean initFromCluster(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String groupName, String configPrefix, List issues, String avroVersion) {
      this.avroVersion = avroVersion;
      return this.init(context, dataFormat, groupName, configPrefix, issues);
   }

   private boolean validateDataGenerator(ProtoConfigurableEntity.Context context, DataFormat dataFormat, String groupName, String configPrefix, List issues) {
      boolean valid = true;
      DataGeneratorFactoryBuilder builder = new DataGeneratorFactoryBuilder(context, dataFormat.getGeneratorFormat());
      if (this.charset == null || this.charset.trim().isEmpty()) {
         this.charset = StandardCharsets.UTF_8.name();
      }

      Charset cSet;
      try {
         cSet = Charset.forName(this.charset);
      } catch (UnsupportedCharsetException var11) {
         cSet = StandardCharsets.UTF_8;
         issues.add(context.createConfigIssue(groupName, configPrefix + ".charset", DataFormatErrors.DATA_FORMAT_05, new Object[]{this.charset}));
         valid = false;
      }

      builder.setCharset(cSet);
      switch (dataFormat) {
         case TEXT:
            builder.setConfig("text.fieldPath", this.textFieldPath);
            builder.setConfig("text.recordSeparatorIfNull", this.textEmptyLineIfNull);
            builder.setConfig("text.recordSeparator", this.textRecordSeparator);
            builder.setConfig("missingField", this.textFieldMissingAction);
            break;
         case BINARY:
            builder.setConfig("binary.fieldPath", this.binaryFieldPath);
            break;
         case JSON:
            builder.setMode(this.jsonMode.getFormat());
            break;
         case DELIMITED:
            this.configureDelimitedDataGenerator(builder);
         case SDC_JSON:
         default:
            break;
         case AVRO:
            valid &= this.configureAvroDataGenerator(context, groupName, configPrefix, issues, builder);
            break;
         case XML:
            builder.setConfig("xml.prettyFormat", this.xmlPrettyPrint);
            builder.setConfig("xml.schemaValidation", this.xmlValidateSchema);
            builder.setConfig("xml.validationSchemas", ImmutableList.of(this.xmlSchema));
            break;
         case PARQUET:
            valid &= this.parquetFormatConfig.configure(builder, context, issues);
            break;
         case PROTOBUF:
            ((DataGeneratorFactoryBuilder)((DataGeneratorFactoryBuilder)builder.setConfig("protobuf.proto.descriptor.file", this.protoDescriptorFile)).setConfig("protobuf.message.type", this.messageType)).setConfig("protobuf.delimited", this.isDelimited);
            break;
         case WHOLE_FILE:
            builder.setConfig("includeChecksumInTheEvents", this.includeChecksumInTheEvents);
            builder.setConfig("checksumAlgorithm", this.checksumAlgorithm);
      }

      if (valid) {
         try {
            this.dataGeneratorFactory = (DataGeneratorFactory)builder.build();
         } catch (Exception var10) {
            LOG.error(DataFormatErrors.DATA_FORMAT_201.getMessage(), var10.toString(), var10);
            issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_201, new Object[]{var10.toString(), var10}));
            valid = false;
         }
      }

      return valid;
   }

   private void configureDelimitedDataGenerator(DataGeneratorFactoryBuilder builder) {
      builder.setMode(this.csvFileFormat);
      builder.setMode(this.csvHeader);
      if (this.csvReplaceNewLines) {
         builder.setConfig("delimited.replaceNewLinesString", this.csvReplaceNewLinesString);
      }

      builder.setConfig("separatorString", this.csvCustomSeparator);
      builder.setConfig("delimiterChar", this.csvCustomDelimiter);
      builder.setConfig("escapeChar", this.csvCustomEscape);
      builder.setConfig("quoteChar", this.csvCustomQuote);
      builder.setConfig("quoteMode", this.csvQuoteMode.getQuoteMode());
      builder.setConfig("multiCharacterFieldDelimiter", this.multiCharacterFieldDelimiter);
      builder.setConfig("multiCharacterLineDelimiter", this.multiCharacterLineDelimiter);
   }

   private boolean configureAvroDataGenerator(ProtoConfigurableEntity.Context context, String groupName, String configPrefix, List issues, DataGeneratorFactoryBuilder builder) {
      boolean valid = true;
      Schema schema = null;
      Map defaultValues = new HashMap();
      if (this.avroSchemaSource == DestinationAvroSchemaSource.INLINE) {
         try {
            schema = AvroTypeUtilInterface.parseSchema(this.avroSchema);
         } catch (Exception var11) {
            issues.add(context.createConfigIssue(groupName, configPrefix + ".avroSchema", DataFormatErrors.DATA_FORMAT_300, new Object[]{var11.toString(), var11}));
            valid = false;
         }
      }

      if (schema != null) {
         try {
            if (StringUtils.isEmpty(this.avroVersion)) {
               this.avroVersion = Schema.class.getPackage().getImplementationVersion();
            }

            defaultValues.putAll(AvroServiceProvider.getAvroTypeUtil(this.avroVersion).getDefaultValuesFromSchema(schema, new HashSet()));
         } catch (IOException var10) {
            issues.add(context.createConfigIssue(groupName, configPrefix + ".avroSchema", DataFormatErrors.DATA_FORMAT_301, new Object[]{var10.toString(), var10}));
            valid = false;
         }

         builder.setConfig("avro.schema", this.avroSchema);
         builder.setConfig("avro.defaultValues", defaultValues);
      }

      builder.setConfig("avro.avroSchemaSource", this.avroSchemaSource);
      builder.setConfig("avro.schemaRegistryUrls", this.schemaRegistryUrls);
      builder.setConfig("avro.basicAuthUserInfo", this.basicAuthUserInfo.get());
      if ((this.avroSchemaSource == DestinationAvroSchemaSource.INLINE || this.avroSchemaSource == DestinationAvroSchemaSource.HEADER) && this.registerSchema) {
         builder.setConfig("avro.subject", this.subjectToRegister);
         builder.setConfig("avro.schemaRegistryUrls", this.schemaRegistryUrlsForRegistration);
         builder.setConfig("avro.basicAuthUserInfo", this.basicAuthUserInfoForRegistration.get());
      } else if (this.schemaLookupMode == AvroSchemaLookupMode.SUBJECT) {
         builder.setConfig("avro.subject", this.subject);
      } else {
         builder.setConfig("avro.schemaId", this.schemaId);
      }

      builder.setConfig("avro.includeSchema", this.includeSchema);
      builder.setConfig("avro.registerSchema", this.registerSchema);
      builder.setConfig("avro.compressionCodec", this.avroCompression.getCodecName());
      return valid;
   }

   private boolean validateProtobufFormat(ProtoConfigurableEntity.Context context, String groupName, String configPrefix, List issues) {
      boolean valid = true;
      if (StringUtils.isEmpty(this.protoDescriptorFile)) {
         issues.add(context.createConfigIssue(groupName, configPrefix + ".protoDescriptorFile", DataFormatErrors.DATA_FORMAT_07, new Object[0]));
         valid = false;
      } else {
         File file = new File(context.getResourcesDirectory(), this.protoDescriptorFile);
         if (!file.exists()) {
            issues.add(context.createConfigIssue(groupName, configPrefix + ".protoDescriptorFile", DataFormatErrors.DATA_FORMAT_09, new Object[]{file.getAbsolutePath()}));
            valid = false;
         }

         if (StringUtils.isEmpty(this.messageType)) {
            issues.add(context.createConfigIssue(groupName, configPrefix + ".messageType", DataFormatErrors.DATA_FORMAT_08, new Object[0]));
            valid = false;
         }
      }

      return valid;
   }

   private boolean validateBinaryFormat(ProtoConfigurableEntity.Context context, String groupName, String configPrefix, List issues) {
      boolean valid = true;
      if (StringUtils.isEmpty(this.binaryFieldPath)) {
         issues.add(context.createConfigIssue(groupName, configPrefix + ".binaryFieldPath", DataFormatErrors.DATA_FORMAT_200, new Object[0]));
         valid = false;
      }

      return valid;
   }

   private boolean validateTextFormat(ProtoConfigurableEntity.Context context, String groupName, String configPrefix, List issues) {
      boolean valid = true;
      if (StringUtils.isEmpty(this.textFieldPath)) {
         issues.add(context.createConfigIssue(groupName, configPrefix + ".textFieldPath", DataFormatErrors.DATA_FORMAT_200, new Object[0]));
         valid = false;
      }

      return valid;
   }

   private boolean validateWholeFileFormat(ProtoConfigurableEntity.Context context, String groupName, String configPrefix, List issues) {
      boolean valid = true;
      if (StringUtils.isEmpty(this.fileNameEL)) {
         issues.add(context.createConfigIssue(groupName, configPrefix + ".fileNameEL", DataFormatErrors.DATA_FORMAT_200, new Object[0]));
         valid = false;
      }

      return valid;
   }
}
