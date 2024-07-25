package com.streamsets.pipeline.cluster;

import com.streamsets.pipeline.BootstrapCluster;
import com.streamsets.pipeline.EmbeddedSDC;
import com.streamsets.pipeline.EmbeddedSDCPool;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.impl.ClusterFunction;
import com.streamsets.pipeline.spark.RecordCloner;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClusterFunctionImpl implements ClusterFunction {
   private static final Logger LOG = LoggerFactory.getLogger(ClusterFunctionImpl.class);
   private static final boolean IS_TRACE_ENABLED;
   private static volatile EmbeddedSDCPool sdcPool;
   private static volatile boolean initialized;
   private static volatile String errorStackTrace;
   private volatile Object offset;
   private static final String GET_BATCH = "getBatch";
   private static final String SET_ERRORS = "setErrors";
   private static final String CONTINUE_PROCESSING = "continueProcessing";

   private static synchronized void initialize(Properties properties, String id, String rootDataDir) throws Exception {
      if (!initialized) {
         File dataDir = new File(System.getProperty("user.dir"), "data");
         FileUtils.copyDirectory(new File(rootDataDir), dataDir);
         System.setProperty("sdc.data.dir", dataDir.getAbsolutePath());
         Utils.setSdcIdCallable(() -> {
            return id;
         });
         sdcPool = EmbeddedSDCPool.createPool(properties);
         initialized = true;
      }
   }

   public void setSparkProcessorCount(int count) {
      sdcPool.setSparkProcessorCount(count);
   }

   public static synchronized boolean isInitialized() {
      return initialized;
   }

   public static ClusterFunction create(Properties properties, String id, String rootDataDir) throws Exception {
      initialize((Properties)Utils.checkNotNull(properties, "Properties"), id, rootDataDir);
      ClusterFunctionImpl fn = new ClusterFunctionImpl();
      fn.setSparkProcessorCount(BootstrapCluster.getSparkProcessorLibraryNames().size());
      return fn;
   }

   public Iterator startBatch(List batch) throws Exception {
      if (IS_TRACE_ENABLED) {
         LOG.trace("In executor function  " + Thread.currentThread().getName() + ": " + batch.size());
      }

      if (errorStackTrace != null) {
         LOG.info("Not proceeding as error in previous run");
         throw new RuntimeException(errorStackTrace);
      } else {
         EmbeddedSDC sdc = null;

         Iterator var4;
         try {
            sdc = sdcPool.getNotStartedSDC();
            ClusterSource source = sdc.getSource();
            this.offset = source.put(batch);
            var4 = getNextBatch(0, sdc);
         } catch (Error | Exception var13) {
            errorStackTrace = getErrorStackTrace(var13);
            throw new RuntimeException(errorStackTrace);
         } finally {
            if (sdc != null) {
               if (IS_TRACE_ENABLED) {
                  LOG.trace("Checking SDC: " + sdc + " back in after starting batch");
               }

               try {
                  sdcPool.checkInAfterReadingBatch(0, sdc);
               } catch (Exception var12) {
                  errorStackTrace = getErrorStackTrace(var12);
                  throw new RuntimeException(errorStackTrace);
               }
            }

         }

         return var4;
      }
   }

   public static Iterator getNextBatch(int id, EmbeddedSDC sdc) {
      return (Iterator)Optional.ofNullable(sdc.getSparkProcessorAt(id)).flatMap((t) -> {
         try {
            Object processor = t.getClass().getMethod("get").invoke(t);
            Method getBatch = processor.getClass().getDeclaredMethod("getBatch");
            List cloned = new ArrayList();
            Iterator batch = (Iterator)getBatch.invoke(processor);
            batch.forEachRemaining((record) -> {
               cloned.add(RecordCloner.clone(record));
            });
            return Optional.of(cloned.iterator());
         } catch (Exception var5) {
            throw new RuntimeException(var5);
         }
      }).orElse(Collections.emptyIterator());
   }

   public void writeErrorRecords(Iterator errors, int id) throws Exception {
      EmbeddedSDC sdc = sdcPool.getSDCBatchRead(id);

      try {
         Optional.ofNullable(sdc.getSparkProcessorAt(id)).ifPresent((t) -> {
            try {
               Object processor = t.getClass().getMethod("get").invoke(t);
               Method setErrors = processor.getClass().getDeclaredMethod("setErrors", Iterator.class);
               setErrors.invoke(processor, errors);
            } catch (Exception var4) {
               throw new RuntimeException(var4);
            }
         });
      } finally {
         if (sdc != null) {
            if (IS_TRACE_ENABLED) {
               LOG.trace("Checking SDC: " + sdc + " back in after writing errors for id " + id);
            }

            sdcPool.checkInAfterReadingBatch(id, sdc);
         }

      }

   }

   public Iterator forwardTransformedBatch(Iterator batch, int id) throws Exception {
      EmbeddedSDC sdc = sdcPool.getSDCBatchRead(id);

      Iterator var4;
      try {
         var4 = doForward(batch, id, sdc);
      } finally {
         if (sdc != null) {
            if (IS_TRACE_ENABLED) {
               LOG.trace("Checking SDC: " + sdc + " back in after writing batch for id " + id + 1);
            }

            try {
               sdcPool.checkInAfterReadingBatch(id + 1, sdc);
            } catch (Exception var11) {
               errorStackTrace = getErrorStackTrace(var11);
               throw new RuntimeException(errorStackTrace);
            }
         }

      }

      return var4;
   }

   public static Iterator doForward(Iterator batch, int id, EmbeddedSDC sdc) {
      return (Iterator)Optional.ofNullable(sdc.getSparkProcessorAt(id)).map((t) -> {
         try {
            Object processor = t.getClass().getMethod("get").invoke(t);
            Method continueProcessing = processor.getClass().getDeclaredMethod("continueProcessing", Iterator.class);
            continueProcessing.invoke(processor, batch);
            return getNextBatch(id + 1, sdc);
         } catch (Exception var6) {
            throw new RuntimeException(var6);
         }
      }).orElse(Collections.emptyIterator());
   }

   private static String getErrorStackTrace(Throwable e) {
      StringWriter errorWriter = new StringWriter();
      PrintWriter pw = new PrintWriter(errorWriter);
      pw.println();
      e.printStackTrace(pw);
      pw.flush();
      return errorWriter.toString();
   }

   public void shutdown() throws Exception {
      LOG.info("Shutdown");
      Utils.checkState(initialized, "Not initialized");
      sdcPool.shutdown();
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
      initialized = false;
   }
}
