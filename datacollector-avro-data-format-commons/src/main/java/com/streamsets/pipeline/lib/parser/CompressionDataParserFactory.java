package com.streamsets.pipeline.lib.parser;

import com.streamsets.pipeline.lib.data.DataFactory;
import java.io.InputStream;
import java.io.Reader;

public class CompressionDataParserFactory extends DataParserFactory {
   private final DataParserFactory dataParserFactory;
   private final DataFactory.Settings settings;

   public CompressionDataParserFactory(DataFactory.Settings settings, DataParserFactory dataParserFactory) {
      super(settings);
      this.settings = settings;
      this.dataParserFactory = dataParserFactory;
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return new CompressionDataParser(id, is, offset, this.settings.getCompression(), this.settings.getCompressionLibrary(), this.settings.getFilePatternInArchive(), this.dataParserFactory);
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      return this.dataParserFactory.getParser(id, reader, offset);
   }
}
