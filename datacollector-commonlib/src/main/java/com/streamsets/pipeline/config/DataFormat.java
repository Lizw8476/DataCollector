package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.lib.generator.DataGeneratorFormat;
import com.streamsets.pipeline.lib.parser.DataParserFormat;

@GenerateResourceBundle
public enum DataFormat implements Label {
   TEXT("Text", DataParserFormat.TEXT, DataGeneratorFormat.TEXT),
   JSON("JSON", DataParserFormat.JSON, DataGeneratorFormat.JSON),
   DELIMITED("Delimited", DataParserFormat.DELIMITED, DataGeneratorFormat.DELIMITED),
   XML("XML", DataParserFormat.XML, DataGeneratorFormat.XML),
   SDC_JSON("SDC Record", DataParserFormat.SDC_RECORD, DataGeneratorFormat.SDC_RECORD),
   LOG("Log", DataParserFormat.LOG, null),
   AVRO("Avro", DataParserFormat.AVRO, DataGeneratorFormat.AVRO),
   BINARY("Binary", DataParserFormat.BINARY, DataGeneratorFormat.BINARY),
   PROTOBUF("Protobuf", DataParserFormat.PROTOBUF, DataGeneratorFormat.PROTOBUF),
   DATAGRAM("Datagram", DataParserFormat.DATAGRAM, null),
   WHOLE_FILE("Whole File", DataParserFormat.WHOLE_FILE, DataGeneratorFormat.WHOLE_FILE),
   SYSLOG("Syslog", DataParserFormat.SYSLOG, null),
   NETFLOW("Netflow", DataParserFormat.NETFLOW, null),
   EXCEL("Excel", DataParserFormat.EXCEL, null),
   FLOWFILE("Nifi FlowFile", DataParserFormat.FLOWFILE, null),
   PARQUET("Parquet", DataParserFormat.PARQUET, DataGeneratorFormat.PARQUET);

   private final String label;
   private final DataParserFormat parserFormat;
   private final DataGeneratorFormat generatorFormat;

   private DataFormat(String label, DataParserFormat parserFormat, DataGeneratorFormat generatorFormat) {
      this.label = label;
      this.parserFormat = parserFormat;
      this.generatorFormat = generatorFormat;
   }

   public String getLabel() {
      return this.label;
   }

   public DataParserFormat getParserFormat() {
      return this.parserFormat;
   }

   public DataGeneratorFormat getGeneratorFormat() {
      return this.generatorFormat;
   }

   // $FF: synthetic method
   private static DataFormat[] $values() {
      return new DataFormat[]{TEXT, JSON, DELIMITED, XML, SDC_JSON, LOG, AVRO, BINARY, PROTOBUF, DATAGRAM, WHOLE_FILE, SYSLOG, NETFLOW, EXCEL, FLOWFILE, PARQUET};
   }
}
