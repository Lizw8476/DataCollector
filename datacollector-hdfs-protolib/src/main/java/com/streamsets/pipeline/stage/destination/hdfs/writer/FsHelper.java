package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;

interface FsHelper {
   Path getPath(FileSystem var1, Date var2, Record var3) throws StageException, IOException;

   void commitOldFiles(FileSystem var1) throws StageException, IOException;

   void handleAlreadyExistingFile(FileSystem var1, Path var2) throws IOException, StageException;

   Path renameAndGetPath(FileSystem var1, Path var2) throws IOException, StageException;

   OutputStream create(FileSystem var1, Path var2) throws IOException;

   StreamCloseEventHandler getStreamCloseEventHandler();
}
