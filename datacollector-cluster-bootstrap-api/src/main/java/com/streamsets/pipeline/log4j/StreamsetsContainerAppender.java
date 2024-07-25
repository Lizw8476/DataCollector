package com.streamsets.pipeline.log4j;

import java.io.File;
import java.io.Flushable;
import java.io.IOException;
import java.io.OutputStream;
import org.apache.log4j.FileAppender;

public class StreamsetsContainerAppender extends FileAppender implements Flushable {
   private String containerLogDir;
   private String containerLogFile;

   public synchronized void activateOptions() {
      try {
         this.containerLogDir = System.getProperty("yarn.app.container.log.dir");
         if (this.containerLogDir == null) {
            System.err.println("WARN: yarn app container log dir was not set, writing to stderr");
            this.setWriter(this.createWriter(new SystemErrStream()));
         } else {
            this.containerLogFile = System.getProperty("hadoop.root.logfile", "syslog");
            this.setFile((new File(this.containerLogDir, this.containerLogFile)).toString());
            this.setAppend(true);
            super.activateOptions();
         }

      } catch (Throwable var2) {
         var2.printStackTrace(System.err);
         System.err.flush();
         if (var2 instanceof Error) {
            throw (Error)var2;
         } else if (var2 instanceof RuntimeException) {
            throw (RuntimeException)var2;
         } else {
            throw new RuntimeException(var2);
         }
      }
   }

   public void flush() {
      if (this.qw != null) {
         this.qw.flush();
      }

   }

   private static class SystemErrStream extends OutputStream {
      public SystemErrStream() {
      }

      public void close() {
      }

      public void flush() {
         System.err.flush();
      }

      public void write(byte[] b) throws IOException {
         System.err.write(b);
      }

      public void write(byte[] b, int off, int len) throws IOException {
         System.err.write(b, off, len);
      }

      public void write(int b) throws IOException {
         System.err.write(b);
      }
   }
}
