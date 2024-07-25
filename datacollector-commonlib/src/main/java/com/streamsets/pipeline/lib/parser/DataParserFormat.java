package com.streamsets.pipeline.lib.parser;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.Compression;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.data.DataFormat;
import com.streamsets.pipeline.lib.parser.avro.AvroDataParserFactory;
import com.streamsets.pipeline.lib.parser.binary.BinaryDataParserFactory;
import com.streamsets.pipeline.lib.parser.delimited.DelimitedDataParserFactory;
import com.streamsets.pipeline.lib.parser.excel.WorkbookParserFactory;
import com.streamsets.pipeline.lib.parser.flowfile.FlowFileParserFactory;
import com.streamsets.pipeline.lib.parser.json.JsonDataParserFactory;
import com.streamsets.pipeline.lib.parser.log.LogDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogDataParserFactory;
import com.streamsets.pipeline.lib.parser.parquet.ParquetDataParserFactory;
import com.streamsets.pipeline.lib.parser.protobuf.ProtobufDataParserFactory;
import com.streamsets.pipeline.lib.parser.sdcrecord.SdcRecordDataParserFactory;
import com.streamsets.pipeline.lib.parser.text.TextDataParserFactory;
import com.streamsets.pipeline.lib.parser.udp.DatagramParserFactory;
import com.streamsets.pipeline.lib.parser.wholefile.WholeFileDataParserFactory;
import com.streamsets.pipeline.lib.parser.xml.XmlDataParserFactory;
import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.Set;

public enum DataParserFormat implements DataFormat {
   TEXT(TextDataParserFactory.class, TextDataParserFactory.MODES, TextDataParserFactory.CONFIGS),
   JSON(JsonDataParserFactory.class, JsonDataParserFactory.MODES, JsonDataParserFactory.CONFIGS),
   XML(XmlDataParserFactory.class, XmlDataParserFactory.MODES, XmlDataParserFactory.CONFIGS),
   DELIMITED(DelimitedDataParserFactory.class, DelimitedDataParserFactory.MODES, DelimitedDataParserFactory.CONFIGS),
   SDC_RECORD(SdcRecordDataParserFactory.class, SdcRecordDataParserFactory.MODES, SdcRecordDataParserFactory.CONFIGS),
   LOG(LogDataParserFactory.class, LogDataParserFactory.MODES, LogDataParserFactory.CONFIGS),
   AVRO(AvroDataParserFactory.class, AvroDataParserFactory.MODES, AvroDataParserFactory.CONFIGS),
   BINARY(BinaryDataParserFactory.class, BinaryDataParserFactory.MODES, BinaryDataParserFactory.CONFIGS),
   PROTOBUF(ProtobufDataParserFactory.class, ProtobufDataParserFactory.MODES, ProtobufDataParserFactory.CONFIGS),
   DATAGRAM(DatagramParserFactory.class, DatagramParserFactory.MODES, DatagramParserFactory.CONFIGS),
   WHOLE_FILE(WholeFileDataParserFactory.class, WholeFileDataParserFactory.MODES, WholeFileDataParserFactory.CONFIGS),
   SYSLOG(SyslogDataParserFactory.class, SyslogDataParserFactory.MODES, SyslogDataParserFactory.CONFIGS),
   NETFLOW(NetflowDataParserFactory.class, NetflowDataParserFactory.MODES, NetflowDataParserFactory.CONFIGS),
   EXCEL(WorkbookParserFactory.class, WorkbookParserFactory.MODES, WorkbookParserFactory.CONFIGS),
   FLOWFILE(FlowFileParserFactory.class, FlowFileParserFactory.MODES, FlowFileParserFactory.CONFIGS),
   PARQUET(ParquetDataParserFactory.class, ParquetDataParserFactory.MODES, ParquetDataParserFactory.CONFIGS);

   private final Class klass;
   private final Constructor constructor;
   private final Set modes;
   private Map configs;

   private DataParserFormat(Class klass, Set modes, Map configs) {
      this.klass = klass;

      try {
         this.constructor = klass.getConstructor(DataFactory.Settings.class);
         Utils.checkState((this.constructor.getModifiers() & 1) != 0, Utils.formatL("Constructor for DataFactory '{}' must be public", new Object[]{klass.getName()}));
      } catch (Exception var7) {
         throw new RuntimeException(Utils.format("Could not obtain constructor '<init>({})' for DataFactory '{}': {}", new Object[]{DataFactory.Settings.class, klass.getName(), var7.toString()}), var7);
      }

      this.modes = modes;
      this.configs = configs;
   }

   public Set getModes() {
      return this.modes;
   }

   public Map getConfigs() {
      return this.configs;
   }

   public DataParserFactory create(DataFactory.Settings settings) {
      try {
         DataParserFactory dataParserFactory = (DataParserFactory)this.constructor.newInstance(settings);
         if (settings.getCompression() != Compression.NONE) {
            dataParserFactory = new CompressionDataParserFactory(settings, (DataParserFactory)dataParserFactory);
         }

         return (DataParserFactory)dataParserFactory;
      } catch (Exception var4) {
         Throwable cause = var4;
         if (var4.getCause() != null) {
            cause = var4.getCause();
         }

         throw new RuntimeException(Utils.format("Could not create DataFactory instance for '{}': {}", new Object[]{this.klass.getName(), ((Throwable)cause).toString()}), (Throwable)cause);
      }
   }

   // $FF: synthetic method
   private static DataParserFormat[] $values() {
      return new DataParserFormat[]{TEXT, JSON, XML, DELIMITED, SDC_RECORD, LOG, AVRO, BINARY, PROTOBUF, DATAGRAM, WHOLE_FILE, SYSLOG, NETFLOW, EXCEL, FLOWFILE, PARQUET};
   }
}
