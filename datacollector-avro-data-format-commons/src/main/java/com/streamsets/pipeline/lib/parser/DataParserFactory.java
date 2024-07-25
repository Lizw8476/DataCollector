package com.streamsets.pipeline.lib.parser;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.Map;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.apache.parquet.io.InputFile;

public abstract class DataParserFactory extends DataFactory {
   private static final int DEFAULT_MAX_RECORD_LENGTH = 1024;
   private static final int STRING_BUILDER_POOL_MIN_SIZE = 1;

   protected DataParserFactory(DataFactory.Settings settings) {
      super(settings);
      Utils.checkState(settings.getMaxRecordLen() != 0, "maxDataLen has not been set");
   }

   public DataParser getParser(String id, byte[] data, int offset, int len) throws DataParserException {
      return this.getParser(id, (InputStream)(new ByteArrayInputStream(data, offset, len)), (String)"0");
   }

   public DataParser getParser(String id, byte[] data) throws DataParserException {
      return this.getParser(id, data, 0, data.length);
   }

   public DataParser getParser(String id, String data) throws DataParserException {
      return this.getParser((String)id, (Reader)(new StringReader(data)));
   }

   public DataParser getParser(String id, Reader reader) throws DataParserException {
      return this.getParser(id, reader, 0L);
   }

   public DataParser getParser(File file, String fileOffset) throws DataParserException {
      try {
         return this.getParser(file.getName(), (InputStream)(new FileInputStream(file)), (String)fileOffset);
      } catch (FileNotFoundException var4) {
         throw new DataParserException(Errors.DATA_PARSER_00, new Object[]{file.getAbsolutePath(), var4.toString(), var4});
      }
   }

   public abstract DataParser getParser(String var1, InputStream var2, String var3) throws DataParserException;

   public DataParser getParser(String id, InputFile in, String offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   public abstract DataParser getParser(String var1, Reader var2, long var3) throws DataParserException;

   public DataParser getParser(String id, File file, String offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   public DataParser getParser(String id, Map metadata, FileRef fileRef) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   protected OverrunReader createReader(InputStream is) {
      Reader bufferedReader = new BufferedReader(new InputStreamReader(is, this.getSettings().getCharset()));
      return new OverrunReader(bufferedReader, this.getSettings().getOverRunLimit(), false, this.getSettings().getRemoveCtrlChars());
   }

   protected OverrunReader createReader(Reader reader) {
      return new OverrunReader(this.bufferReader(reader), this.getSettings().getOverRunLimit(), false, this.getSettings().getRemoveCtrlChars());
   }

   private Reader bufferReader(Reader reader) {
      return (Reader)(reader instanceof BufferedReader ? reader : new BufferedReader(reader));
   }

   protected GenericObjectPool getStringBuilderPool(DataFactory.Settings settings) {
      int maxRecordLen = this.getSettings().getMaxRecordLen();
      int poolSize = this.getSettings().getStringBuilderPoolSize();
      GenericObjectPoolConfig stringBuilderPoolConfig = new GenericObjectPoolConfig();
      stringBuilderPoolConfig.setMaxTotal(poolSize);
      stringBuilderPoolConfig.setMinIdle(1);
      stringBuilderPoolConfig.setMaxIdle(poolSize);
      stringBuilderPoolConfig.setBlockWhenExhausted(false);
      return new GenericObjectPool(new StringBuilderPoolFactory(maxRecordLen > 0 ? maxRecordLen : 1024), stringBuilderPoolConfig);
   }

   public void destroy() {
   }
}
