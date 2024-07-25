package com.streamsets.datacollector.util;

import com.google.common.base.Joiner;
import com.google.common.collect.EvictingQueue;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.util.SystemProcess;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SystemProcessImpl implements SystemProcess {
   private static final Logger LOG = LoggerFactory.getLogger(SystemProcessImpl.class);
   private static final AtomicLong fileCounter = new AtomicLong(0L);
   private static final int OUT_FILE_LIMIT = 50;
   static final String OUT_EXT = ".out";
   static final String ERR_EXT = ".err";
   private static final Method DESTROY_FORCIBLY;
   protected ImmutableList args;
   private final File tempDir;
   private final File input = new File("/dev/null");
   private final File output;
   private final File error;
   private SimpleFileTailer outputTailer;
   private SimpleFileTailer errorTailer;
   private Process delegate;

   SystemProcessImpl(String name, File tempDir, File logDir) {
      String id = nextId();
      this.tempDir = tempDir;
      this.output = new File(logDir, Utils.format("{}-{}{}", new Object[]{name, id, ".out"}));
      this.error = new File(logDir, Utils.format("{}-{}{}", new Object[]{name, id, ".err"}));
   }

   public SystemProcessImpl(String name, File tempDir, List args) {
      clean(tempDir, 50);
      String id = nextId();
      this.output = new File(tempDir, Utils.format("{}-{}{}", new Object[]{name, id, ".out"}));
      this.error = new File(tempDir, Utils.format("{}-{}{}", new Object[]{name, id, ".err"}));
      this.tempDir = tempDir;
      this.args = ImmutableList.copyOf(args);
   }

   private static String nextId() {
      NumberFormat numberFormat = NumberFormat.getInstance();
      numberFormat.setMinimumIntegerDigits(10);
      numberFormat.setGroupingUsed(false);
      SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss");
      return Utils.format("{}-{}", new Object[]{dateFormat.format(new Date()), numberFormat.format(fileCounter.incrementAndGet())});
   }

   static void clean(File tempDir, int limit) {
      String[] files = tempDir.list((dir, name) -> {
         return name.endsWith(".out") || name.endsWith(".err");
      });
      if (files != null && files.length > limit) {
         List fileList = new ArrayList(files.length);
         fileList.addAll(Arrays.asList(files));
         Collections.sort(fileList);

         while(fileList.size() > limit) {
            File file = new File(tempDir, (String)fileList.remove(0));
            if (!FileUtils.deleteQuietly(file)) {
               LOG.warn("Could not delete: {}", file);
            }
         }
      }

   }

   public void start() throws IOException {
      this.start(new HashMap());
   }

   public void start(Map env) throws IOException {
      Utils.checkState(this.output.createNewFile(), Utils.formatL("Could not create output file: {}", new Object[]{this.output}));
      Utils.checkState(this.error.createNewFile(), Utils.formatL("Could not create error file: {}", new Object[]{this.error}));
      Utils.checkState(this.delegate == null, "start can only be called once");
      LOG.info("Standard output for process written to file: " + this.output);
      LOG.info("Standard error for process written to file: " + this.error);
      ProcessBuilder processBuilder = (new ProcessBuilder(new String[0])).redirectInput(this.input).redirectOutput(this.output).redirectError(this.error).directory(this.tempDir).command(this.args);
      processBuilder.environment().putAll(env);
      LOG.info("Starting: " + this.args);
      this.delegate = processBuilder.start();
      ThreadUtil.sleep(100L);
      this.outputTailer = new SimpleFileTailer(this.output);
      this.errorTailer = new SimpleFileTailer(this.error);
   }

   public String getCommand() {
      return Joiner.on(" ").join(this.args);
   }

   public boolean isAlive() {
      return this.delegate != null && isAlive(this.delegate);
   }

   public void cleanup() {
      if (this.outputTailer != null) {
         this.outputTailer.close();
      }

      if (this.errorTailer != null) {
         this.errorTailer.close();
      }

      this.kill(5000L);
   }

   public Collection getAllOutput() {
      return (Collection)(this.outputTailer != null ? this.outputTailer.getAllData() : new ArrayList());
   }

   public Collection getAllError() {
      return (Collection)(this.errorTailer != null ? this.errorTailer.getAllData() : new ArrayList());
   }

   public Collection getOutput() {
      return (Collection)(this.outputTailer != null ? this.outputTailer.getData() : new ArrayList());
   }

   public Collection getError() {
      return (Collection)(this.errorTailer != null ? this.errorTailer.getData() : new ArrayList());
   }

   public void kill(long timeoutBeforeForceKill) {
      if (this.outputTailer != null) {
         this.outputTailer.close();
      }

      if (this.errorTailer != null) {
         this.errorTailer.close();
      }

      if (this.delegate != null && isAlive(this.delegate)) {
         this.delegate.destroy();
         long start = System.currentTimeMillis();

         while(isAlive(this.delegate) && System.currentTimeMillis() - start > timeoutBeforeForceKill && ThreadUtil.sleep(100L)) {
         }

         if (isAlive(this.delegate) && DESTROY_FORCIBLY != null) {
            try {
               DESTROY_FORCIBLY.invoke(this.delegate);
            } catch (Exception var6) {
               LOG.error("Error trying to call destroyForcibly on {}: {}", new Object[]{this.delegate, var6, var6});
            }
         }
      }

   }

   public String toString() {
      return Utils.format("SystemProcess: {} ", new Object[]{Joiner.on(" ").join(this.args)});
   }

   public int exitValue() {
      return this.delegate.exitValue();
   }

   public boolean waitFor(long timeout, TimeUnit unit) {
      return waitFor(this.delegate, timeout, unit);
   }

   private static boolean isAlive(Process process) {
      try {
         process.exitValue();
         return false;
      } catch (IllegalThreadStateException var2) {
         return true;
      }
   }

   private static boolean waitFor(Process process, long timeout, TimeUnit unit) {
      long startTime = System.nanoTime();
      long rem = unit.toNanos(timeout);

      while(true) {
         try {
            process.exitValue();
            return true;
         } catch (IllegalThreadStateException var9) {
            if (rem > 0L) {
               ThreadUtil.sleep(Math.min(TimeUnit.NANOSECONDS.toMillis(rem) + 1L, 100L));
            }

            rem = unit.toNanos(timeout) - (System.nanoTime() - startTime);
            if (rem <= 0L) {
               return false;
            }
         }
      }
   }

   static {
      Method destroyForcibly;
      try {
         destroyForcibly = Process.class.getDeclaredMethod("destroyForcibly");
      } catch (NoSuchMethodException var2) {
         destroyForcibly = null;
      }

      DESTROY_FORCIBLY = destroyForcibly;
   }

   private static class SimpleFileTailer {
      private final File file;
      private final EvictingQueue history;
      private final RandomAccessFile randomAccessFile;
      private final byte[] inbuf;

      public SimpleFileTailer(File file) {
         this.file = file;
         this.history = EvictingQueue.create(2500);
         this.inbuf = new byte[65536];

         try {
            this.randomAccessFile = new RandomAccessFile(file, "r");
         } catch (FileNotFoundException var3) {
            throw new RuntimeException(Utils.format("Unexpected error reading output file '{}': {}", new Object[]{file, var3}), var3);
         }
      }

      public void close() {
         IOUtils.closeQuietly(this.randomAccessFile);
      }

      public List getData() {
         List result = new ArrayList();

         try {
            this.readLines(this.randomAccessFile, result);
         } catch (IOException var3) {
            throw new RuntimeException(Utils.format("Error reading from '{}': {}", new Object[]{this.file, var3}), var3);
         }

         this.history.addAll(result);
         return result;
      }

      public Collection getAllData() {
         EvictingQueue result = EvictingQueue.create(2500);
         BufferedReader reader = null;

         try {
            reader = new BufferedReader(new FileReader(this.file));

            String line;
            while((line = reader.readLine()) != null) {
               result.add(line);
            }
         } catch (IOException var12) {
            String msg = Utils.format("Error reading from command output file '{}': {}", new Object[]{this.file, var12});
            throw new RuntimeException(msg, var12);
         } finally {
            if (reader != null) {
               try {
                  reader.close();
               } catch (IOException var11) {
               }
            }

         }

         return result;
      }

      private long readLines(RandomAccessFile reader, List result) throws IOException {
         ByteArrayOutputStream lineBuf = new ByteArrayOutputStream(64);
         long pos = reader.getFilePointer();
         long rePos = pos;

         int num;
         for(boolean seenCR = false; (num = reader.read(this.inbuf)) != -1; pos = reader.getFilePointer()) {
            for(int i = 0; i < num; ++i) {
               byte ch = this.inbuf[i];
               switch (ch) {
                  case 10:
                     seenCR = false;
                     result.add(new String(lineBuf.toByteArray(), StandardCharsets.UTF_8));
                     lineBuf.reset();
                     rePos = pos + (long)i + 1L;
                     break;
                  case 13:
                     if (seenCR) {
                        lineBuf.write(13);
                     }

                     seenCR = true;
                     break;
                  default:
                     if (seenCR) {
                        seenCR = false;
                        result.add(new String(lineBuf.toByteArray(), StandardCharsets.UTF_8));
                        lineBuf.reset();
                        rePos = pos + (long)i + 1L;
                     }

                     lineBuf.write(ch);
               }
            }
         }

         IOUtils.closeQuietly(lineBuf);
         reader.seek(rePos);
         return rePos;
      }
   }
}
