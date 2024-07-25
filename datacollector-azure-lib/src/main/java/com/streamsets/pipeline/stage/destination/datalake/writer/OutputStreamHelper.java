package com.streamsets.pipeline.stage.destination.datalake.writer;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;

public interface OutputStreamHelper {
   String TMP_FILE_PREFIX = "_tmp_";

   OutputStream getOutputStream(String var1) throws StageException, IOException;

   String getTempFilePath(String var1, Record var2, Date var3) throws StageException;

   void commitFile(String var1) throws IOException;

   boolean shouldRoll(DataLakeDataGenerator var1);

   StreamCloseEventHandler getStreamCloseEventHandler();

   default String getDirPathForFile(String tmpFilePath) {
      return tmpFilePath.substring(0, tmpFilePath.lastIndexOf(47));
   }
}
