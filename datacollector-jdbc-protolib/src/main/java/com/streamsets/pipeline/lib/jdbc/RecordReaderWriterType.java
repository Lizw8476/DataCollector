package com.streamsets.pipeline.lib.jdbc;

public enum RecordReaderWriterType {
   JDBC,
   ORACLE;

   // $FF: synthetic method
   private static RecordReaderWriterType[] $values() {
      return new RecordReaderWriterType[]{JDBC, ORACLE};
   }
}
