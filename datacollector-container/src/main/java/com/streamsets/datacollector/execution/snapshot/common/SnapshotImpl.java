package com.streamsets.datacollector.execution.snapshot.common;

import com.streamsets.datacollector.execution.Snapshot;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.util.ContainerError;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

public class SnapshotImpl implements Snapshot, Closeable {
   private SnapshotInfo snapshotInfo;
   private File snapshotFile;
   private InputStream output;

   public SnapshotImpl(SnapshotInfo snapshotInfo, File snapshotFile) {
      this.snapshotInfo = snapshotInfo;
      this.snapshotFile = snapshotFile;
   }

   public SnapshotInfo getInfo() {
      return this.snapshotInfo;
   }

   public InputStream getOutput() throws PipelineRuntimeException {
      if (this.snapshotFile != null) {
         try {
            this.output = new FileInputStream(this.snapshotFile);
            return this.output;
         } catch (Exception var2) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0600, new Object[]{this.snapshotInfo.getId(), this.snapshotInfo.getName(), this.snapshotInfo.getRev(), var2.toString(), var2});
         }
      } else {
         return null;
      }
   }

   public void close() throws IOException {
      this.snapshotInfo = null;
      if (this.snapshotFile != null && this.output != null) {
         this.output.close();
         this.output = null;
         this.snapshotFile = null;
      }

   }
}
