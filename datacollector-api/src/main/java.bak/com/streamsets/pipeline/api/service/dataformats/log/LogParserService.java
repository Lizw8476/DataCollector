package com.streamsets.pipeline.api.service.dataformats.log;

import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import java.io.Reader;
import java.io.StringReader;

public interface LogParserService {
   default DataParser getLogParser(String id, String data) throws DataParserException {
      return this.getLogParser(id, (Reader)(new StringReader(data)));
   }

   default DataParser getLogParser(String id, Reader reader) throws DataParserException {
      return this.getLogParser(id, reader, 0L);
   }

   DataParser getLogParser(String var1, Reader var2, long var3) throws DataParserException;
}
