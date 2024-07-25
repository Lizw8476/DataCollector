package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.StageException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.util.Map;

public interface DataFormatParserService {
   default DataParser getParser(String id, byte[] data, int offset, int len) throws DataParserException {
      return this.getParser(id, (InputStream)(new ByteArrayInputStream(data, offset, len)), (String)"0");
   }

   default DataParser getParser(String id, byte[] data) throws DataParserException {
      return this.getParser(id, data, 0, data.length);
   }

   default DataParser getParser(String id, String data) throws DataParserException {
      return this.getParser((String)id, (Reader)(new StringReader(data)));
   }

   default DataParser getParser(String id, Reader reader) throws DataParserException {
      return this.getParser(id, reader, 0L);
   }

   default DataParser getParser(File file, String fileOffset) throws DataParserException {
      try {
         return this.getParser(file.getName(), (InputStream)(new FileInputStream(file)), (String)fileOffset);
      } catch (FileNotFoundException var4) {
         throw new DataParserException(Errors.DATA_PARSER_00, new Object[]{file.getAbsolutePath(), var4.toString(), var4});
      }
   }

   DataParser getParser(String var1, InputStream var2, String var3) throws DataParserException;

   DataParser getParser(String var1, Reader var2, long var3) throws DataParserException;

   DataParser getParser(String var1, Map var2, FileRef var3) throws DataParserException;

   String getCharset();

   /** @deprecated */
   @Deprecated
   void setStringBuilderPoolSize(int var1);

   /** @deprecated */
   @Deprecated
   int getStringBuilderPoolSize();

   boolean isWholeFileFormat();

   long suggestedWholeFileBufferSize();

   Double wholeFileRateLimit() throws StageException;

   boolean isWholeFileChecksumRequired();
}
