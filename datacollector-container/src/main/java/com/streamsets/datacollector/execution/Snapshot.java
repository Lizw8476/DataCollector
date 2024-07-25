package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.util.PipelineException;
import java.io.Closeable;
import java.io.InputStream;

public interface Snapshot extends Closeable {
   SnapshotInfo getInfo();

   InputStream getOutput() throws PipelineException;
}
