package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.io.OutputStream;

public interface DataFormatGeneratorService {
   DataGenerator getGenerator(OutputStream var1) throws IOException;

   boolean isPlainTextCompatible();

   String getCharset();

   default String getFileFormat() {
      return "";
   }

   boolean isWholeFileFormat();

   String wholeFileFilename(Record var1) throws StageException;

   WholeFileExistsAction wholeFileExistsAction();

   boolean wholeFileIncludeChecksumInTheEvents();

   WholeFileChecksumAlgorithm wholeFileChecksumAlgorithm();
}
