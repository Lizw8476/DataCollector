package com.streamsets.stage.config.definitions;

import com.streamsets.stage.config.data.fileformat.AvroFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.JsonFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.ParquetFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.StringSerializableFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.XmlFileFormatConfig;

public interface DataConfigs {
   FileFormat getFileFormat();

   boolean isUpperCaseSchema();

   default CsvFileFormatConfig getCsvFileFormatConfig() {
      throw new UnsupportedOperationException();
   }

   default JsonFileFormatConfig getJsonFileFormatConfig() {
      throw new UnsupportedOperationException();
   }

   default AvroFileFormatConfig getAvroFileFormatConfig() {
      throw new UnsupportedOperationException();
   }

   default AvroFileFormatConfig getOrcFileFormatConfig() {
      throw new UnsupportedOperationException();
   }

   default ParquetFileFormatConfig getParquetFileFormatConfig() {
      throw new UnsupportedOperationException();
   }

   default XmlFileFormatConfig getXmlFileFormatConfig() {
      throw new UnsupportedOperationException();
   }

   default StringSerializableFileFormatConfig getStringSerializableFileFormatConfig() {
      throw new UnsupportedOperationException();
   }
}
