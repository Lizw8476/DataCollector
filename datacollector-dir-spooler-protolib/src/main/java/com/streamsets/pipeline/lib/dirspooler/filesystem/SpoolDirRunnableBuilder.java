package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.api.PushSource;
import java.util.Map;

public class SpoolDirRunnableBuilder {
   private PushSource.Context context;
   private int threadNumber;
   private int batchSize;
   private Map offsets;
   private String lastSourcFileName;
   private DirectorySpooler spooler;
   private SpoolDirConfigBean conf;
   private WrappedFileSystem fs;
   private SpoolDirBaseContext spoolDirBaseContext;

   public SpoolDirRunnableBuilder context(PushSource.Context context) {
      this.context = context;
      return this;
   }

   public SpoolDirRunnableBuilder threadNumber(int threadNumber) {
      this.threadNumber = threadNumber;
      return this;
   }

   public SpoolDirRunnableBuilder batchSize(int batchSize) {
      this.batchSize = batchSize;
      return this;
   }

   public SpoolDirRunnableBuilder offsets(Map offsets) {
      this.offsets = offsets;
      return this;
   }

   public SpoolDirRunnableBuilder lastSourcFileName(String lastSourcFileName) {
      this.lastSourcFileName = lastSourcFileName;
      return this;
   }

   public SpoolDirRunnableBuilder spooler(DirectorySpooler spooler) {
      this.spooler = spooler;
      return this;
   }

   public SpoolDirRunnableBuilder conf(SpoolDirConfigBean conf) {
      this.conf = conf;
      return this;
   }

   public SpoolDirRunnableBuilder wrappedFileSystem(WrappedFileSystem fs) {
      this.fs = fs;
      return this;
   }

   public SpoolDirRunnableBuilder spoolDirBaseContext(SpoolDirBaseContext spoolDirBaseContext) {
      this.spoolDirBaseContext = spoolDirBaseContext;
      return this;
   }

   public SpoolDirRunnable build() {
      return new SpoolDirRunnable(this.context, this.threadNumber, this.batchSize, this.offsets, this.lastSourcFileName, this.spooler, this.conf, this.fs, this.spoolDirBaseContext);
   }
}
