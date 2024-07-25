package com.streamsets.pipeline.stage.processor.transformer;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;

public class WholeFileTransformerInputStream extends FileInputStream {
   private final String parquetFilePath;

   public WholeFileTransformerInputStream(String parquetFilePath) throws FileNotFoundException {
      super(parquetFilePath);
      this.parquetFilePath = parquetFilePath;
   }

   public void close() throws IOException {
      super.close();
      Path parquetFile = Paths.get(this.parquetFilePath);
      String fileName = parquetFile.getFileName().toString();
      Files.delete(Paths.get(this.parquetFilePath));
      Path crcFilePath = Paths.get(parquetFile.getParent().toString(), "." + fileName + ".crc");
      if (Files.exists(crcFilePath, new LinkOption[0])) {
         Files.delete(crcFilePath);
      }

   }
}
