package com.streamsets.datacollector.util;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProcessUtil {
   private static final Logger LOG = LoggerFactory.getLogger(ProcessUtil.class);

   public static boolean executeCommand(List commandLine, long timeout, ProcessOutput processOutput) {
      try {
         Path outputFile = Files.createTempFile("sdc-process", "out");
         Path errorFile = Files.createTempFile("sdc-process", "err");
         ProcessBuilder builder = new ProcessBuilder(commandLine);
         builder.redirectError(errorFile.toFile());
         builder.redirectOutput(outputFile.toFile());
         Process process = builder.start();
         boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
         if (!finished) {
            process.destroyForcibly();
         }

         processOutput.process(outputFile, errorFile);
         Files.delete(outputFile);
         Files.delete(errorFile);
         return finished && process.exitValue() == 0;
      } catch (Throwable var9) {
         LOG.error("Can't run command: {}", commandLine, var9);
         return false;
      }
   }

   public static Output executeCommandAndLoadOutput(List commandLine, long timeout) {
      StringBuilder stdoutBuilder = new StringBuilder();
      StringBuilder stderrBuilder = new StringBuilder();
      boolean success = executeCommand(commandLine, timeout, (out, err) -> {
         stdoutBuilder.append(com.google.common.io.Files.toString(out.toFile(), Charset.defaultCharset()));
         stderrBuilder.append(com.google.common.io.Files.toString(err.toFile(), Charset.defaultCharset()));
      });
      return new Output(success, stdoutBuilder.toString(), stderrBuilder.toString());
   }

   public interface ProcessOutput {
      void process(Path var1, Path var2) throws Exception;
   }

   public static class Output {
      public final boolean success;
      public final String stdout;
      public final String stderr;

      public Output(boolean success, String stdout, String stderr) {
         this.success = success;
         this.stdout = stdout;
         this.stderr = stderr;
      }
   }
}
