package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.streamsets.pipeline.lib.event.EventCreator;

public final class HdfsEvents {
   public static EventCreator CLOSED_FILE = (new EventCreator.Builder("file-closed", 1)).withRequiredField("filepath").withRequiredField("filename").withRequiredField("length").build();

   private HdfsEvents() {
   }
}
