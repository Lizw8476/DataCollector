package com.streamsets.datacollector.runner.production;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.SourceOffsetJson;
import com.streamsets.datacollector.util.PipelineDirectoryUtil;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OffsetFileUtil {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionSourceOffsetTracker.class);
   private static final String OFFSET_FILE = "offset.json";
   private static final Map<String, String> DEFAULT_OFFSET = Collections.emptyMap();
   private static final int MAX_RETRIES = 5;

   private OffsetFileUtil() {
   }

   public static File getPipelineOffsetFile(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      return new File(PipelineDirectoryUtil.getPipelineDir(runtimeInfo, pipelineName, rev), "offset.json");
   }

   public static Map saveIfEmpty(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      File pipelineOffsetFile = getPipelineOffsetFile(runtimeInfo, pipelineName, rev);
      DataStore ds = new DataStore(pipelineOffsetFile);

      SourceOffset sourceOffset;
      try {
         if (ds.exists()) {
            return readSourceOffsetFromDataStore(ds).getOffsets();
         }

         sourceOffset = new SourceOffset(2, DEFAULT_OFFSET);

         try {
            OutputStream os = ds.getOutputStream();

            try {
               ObjectMapperFactory.get().writeValue(os, BeanHelper.wrapSourceOffset(sourceOffset));
               ds.commit(os);
            } catch (Throwable var15) {
               if (os != null) {
                  try {
                     os.close();
                  } catch (Throwable var14) {
                     var15.addSuppressed(var14);
                  }
               }

               throw var15;
            }

            if (os != null) {
               os.close();
            }
         } finally {
            ds.release();
         }
      } catch (IOException var17) {
         throw new IllegalStateException(var17);
      }

      return sourceOffset.getOffsets();
   }

   public static void saveOffsets(RuntimeInfo runtimeInfo, String pipelineName, String rev, Map offset) {
      LOG.debug("Saving offset {} for pipeline {}", offset, pipelineName);
      SourceOffset sourceOffset = new SourceOffset(2, offset);
      DataStore dataStore = new DataStore(getPipelineOffsetFile(runtimeInfo, pipelineName, rev));

      try {
         OutputStream os = dataStore.getOutputStream();

         try {
            ObjectMapperFactory.get().writeValue(os, BeanHelper.wrapSourceOffset(sourceOffset));
            dataStore.commit(os);
         } catch (Throwable var15) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var14) {
                  var15.addSuppressed(var14);
               }
            }

            throw var15;
         }

         if (os != null) {
            os.close();
         }
      } catch (IOException var16) {
         LOG.error("Failed to save offset={}. Reason {}", new Object[]{sourceOffset.getOffsets(), var16.toString(), var16});
         throw new IllegalStateException(var16);
      } finally {
         dataStore.release();
      }

   }

   public static void saveSourceOffset(RuntimeInfo runtimeInfo, String pipelineName, String rev, SourceOffset offset) {
      LOG.debug("Saving offset {} for pipeline {}", offset, pipelineName);
      DataStore dataStore = new DataStore(getPipelineOffsetFile(runtimeInfo, pipelineName, rev));

      try {
         OutputStream os = dataStore.getOutputStream();

         try {
            ObjectMapperFactory.get().writeValue(os, offset);
            dataStore.commit(os);
         } catch (Throwable var14) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var13) {
                  var14.addSuppressed(var13);
               }
            }

            throw var14;
         }

         if (os != null) {
            os.close();
         }
      } catch (IOException var15) {
         LOG.error("Failed to save offset={}. Reason {}", new Object[]{offset, var15.toString(), var15});
         throw new IllegalStateException(var15);
      } finally {
         dataStore.release();
      }

   }

   public static void resetOffsets(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      saveOffsets(runtimeInfo, pipelineName, rev, DEFAULT_OFFSET);
   }

   public static Map getOffsets(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      SourceOffset sourceOffset = getOffset(runtimeInfo, pipelineName, rev);
      return sourceOffset == null ? DEFAULT_OFFSET : sourceOffset.getOffsets();
   }

   public static String getSourceOffset(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      SourceOffset sourceOffset = getOffset(runtimeInfo, pipelineName, rev);
      if (sourceOffset == null) {
         LOG.warn("Source offset is not present for pipeline: {}", pipelineName);
         sourceOffset = new SourceOffset(2, DEFAULT_OFFSET);
      }

      try {
         return ObjectMapperFactory.get().writeValueAsString(new SourceOffsetJson(sourceOffset));
      } catch (JsonProcessingException var5) {
         throw new IllegalStateException(Utils.format("Failed to fetch source offset: {} for pipeline: {}, error is: {}", new Object[]{sourceOffset, pipelineName, var5.toString(), var5}));
      }
   }

   public static SourceOffset getOffset(RuntimeInfo runtimeInfo, String pipelineName, String rev) {
      int retries = 0;

      while(retries < 5) {
         try {
            File pipelineOffsetFile = getPipelineOffsetFile(runtimeInfo, pipelineName, rev);
            if (pipelineOffsetFile.exists()) {
               DataStore ds = new DataStore(pipelineOffsetFile);
               if (ds.exists()) {
                  return readSourceOffsetFromDataStore(ds);
               }
            }

            return null;
         } catch (IOException var6) {
            LOG.warn(Utils.format("Retrieving offset failed with attempt {} due to {}", new Object[]{retries, var6}), var6);
            ++retries;
         }
      }

      throw new IllegalStateException(Utils.format("Retrieving offset failed for last attempt {}", new Object[]{retries}));
   }

   private static SourceOffset readSourceOffsetFromDataStore(DataStore ds) throws IOException {
      InputStream is = ds.getInputStream();

      SourceOffset var4;
      try {
         SourceOffsetJson sourceOffsetJson = (SourceOffsetJson)ObjectMapperFactory.get().readValue(is, SourceOffsetJson.class);
         SourceOffset sourceOffset = BeanHelper.unwrapSourceOffset(sourceOffsetJson);
         SourceOffsetUpgrader.upgrade(sourceOffset);
         var4 = sourceOffset;
      } catch (Throwable var6) {
         if (is != null) {
            try {
               is.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }
         }

         throw var6;
      }

      if (is != null) {
         is.close();
      }

      return var4;
   }
}
