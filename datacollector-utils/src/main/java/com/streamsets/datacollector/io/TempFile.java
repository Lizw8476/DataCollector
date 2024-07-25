package com.streamsets.datacollector.io;

import java.io.File;
import java.io.IOException;

public class TempFile {
   private TempFile() {
   }

   public static File createFile(String ext) throws IOException {
      return File.createTempFile("streamsets-tmp-", ext);
   }
}
