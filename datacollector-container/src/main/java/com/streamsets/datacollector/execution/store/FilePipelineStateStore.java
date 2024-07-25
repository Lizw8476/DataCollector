package com.streamsets.datacollector.execution.store;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.execution.PipelineState;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.manager.PipelineStateImpl;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.PipelineStateJson;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.LogUtil;
import com.streamsets.datacollector.util.PipelineDirectoryUtil;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileReader;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FilePipelineStateStore implements PipelineStateStore {
   private final RuntimeInfo runtimeInfo;
   private final Configuration configuration;
   public static final String STATE_FILE = "pipelineState.json";
   public static final String STATE_FILE_HISTORY = "pipelineStateHistory.json";
   public static final String STATE = "state";
   private static final Logger LOG = LoggerFactory.getLogger(FilePipelineStateStore.class);

   @Inject
   public FilePipelineStateStore(RuntimeInfo runtimeInfo, Configuration conf) {
      this.runtimeInfo = runtimeInfo;
      this.configuration = conf;
      File stateDir = new File(runtimeInfo.getDataDir(), "runInfo");
      if (!stateDir.exists() && !stateDir.mkdirs() || !stateDir.isDirectory()) {
         throw new RuntimeException(Utils.format("Could not create directory '{}'", new Object[]{stateDir}));
      }
   }

   public void init() {
   }

   public void destroy() {
   }

   public PipelineState edited(String user, String name, String rev, ExecutionMode executionMode, boolean isRemote, Map metadata) throws PipelineStoreException {
      PipelineState pipelineState = null;
      if (this.getPipelineStateFile(name, rev).exists()) {
         pipelineState = this.getState(name, rev);
         Utils.checkState(!pipelineState.getStatus().isActive(), Utils.format("Cannot edit pipeline in state: '{}'", new Object[]{pipelineState.getStatus()}));
      }

      Map attributes = null;
      if (pipelineState == null) {
         attributes = new HashMap();
         attributes.put("IS_REMOTE_PIPELINE", isRemote);
         if (metadata != null) {
            attributes.putAll(metadata);
         }
      }

      return pipelineState != null && pipelineState.getStatus() == PipelineStatus.EDITED && executionMode == pipelineState.getExecutionMode() ? null : this.saveState(user, name, rev, PipelineStatus.EDITED, "Pipeline edited", attributes, executionMode, null, 0, 0L);
   }

   private String getNameAndRevString(String name, String rev) {
      return name + "::" + rev;
   }

   public void delete(String name, String rev) {
      File pipelineStateFile = this.getPipelineStateFile(name, rev);
      FileUtils.deleteQuietly(pipelineStateFile);
   }

   public PipelineState saveState(String user, String name, String rev, PipelineStatus status, String message, Map attributes, ExecutionMode executionMode, String metrics, int retryAttempt, long nextRetryTimeStamp) throws PipelineStoreException {
      this.register(name, rev);
      LOG.debug("Changing state of pipeline '{}','{}','{}' to '{}' in execution mode: '{}';status msg is '{}'", new Object[]{name, rev, user, status, executionMode, message});
      if (attributes == null && this.getPipelineStateFile(name, rev).exists()) {
         attributes = this.getState(name, rev).getAttributes();
         if (attributes.containsKey("issues")) {
            attributes.remove("issues");
         }
      }

      PipelineState pipelineState = new PipelineStateImpl(user, name, rev, status, message, System.currentTimeMillis(), attributes, executionMode, metrics, retryAttempt, nextRetryTimeStamp);
      this.persistPipelineState(pipelineState);
      return pipelineState;
   }

   private PipelineState loadState(String nameAndRev) throws PipelineStoreException {
      PipelineState pipelineState = null;
      String[] nameAndRevArray = nameAndRev.split("::");
      String name = nameAndRevArray[0];
      String rev = nameAndRevArray[1];
      LOG.debug("Loading state from file for pipeline: '{}'::'{}'", name, rev);

      try {
         DataStore ds = new DataStore(this.getPipelineStateFile(name, rev));
         if (ds.exists()) {
            InputStream is = ds.getInputStream();

            try {
               PipelineStateJson pipelineStatusJsonBean = (PipelineStateJson)ObjectMapperFactory.get().readValue(is, PipelineStateJson.class);
               pipelineState = pipelineStatusJsonBean.getPipelineState();
            } catch (Throwable var11) {
               if (is != null) {
                  try {
                     is.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (is != null) {
               is.close();
            }

            return pipelineState;
         } else {
            throw new PipelineStoreException(ContainerError.CONTAINER_0209, new Object[]{this.getPipelineStateFile(name, rev)});
         }
      } catch (IOException var12) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0101, new Object[]{var12.toString(), var12});
      }
   }

   public PipelineState getState(String name, String rev) throws PipelineStoreException {
      return this.loadState(this.getNameAndRevString(name, rev));
   }

   public PipelineState getStateFromRunHistory(String jobId, String jobRunCount) throws PipelineStoreException {
      PipelineState pipelineState = null;

      try {
         DataStore ds = new DataStore(new File(PipelineDirectoryUtil.getPipelineRunHistoryDir(this.runtimeInfo, jobId, jobRunCount), "pipelineState.json"));
         if (ds.exists()) {
            InputStream is = ds.getInputStream();

            try {
               PipelineStateJson pipelineStatusJsonBean = (PipelineStateJson)ObjectMapperFactory.get().readValue(is, PipelineStateJson.class);
               pipelineState = pipelineStatusJsonBean.getPipelineState();
            } catch (Throwable var9) {
               if (is != null) {
                  try {
                     is.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (is != null) {
               is.close();
            }
         }

         return pipelineState;
      } catch (IOException var10) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0101, new Object[]{var10.toString(), var10});
      }
   }

   public List getHistory(String pipelineName, String rev, boolean fromBeginning) throws PipelineStoreException {
      if (this.pipelineDirExists(pipelineName, rev) && this.pipelineStateHistoryFileExists(pipelineName, rev)) {
         try {
            Reader reader = new FileReader(this.getPipelineStateHistoryFile(pipelineName, rev));

            List var14;
            label43: {
               List var10;
               try {
                  ObjectMapper objectMapper = ObjectMapperFactory.get();
                  JsonParser jsonParser = objectMapper.getFactory().createParser(reader);
                  MappingIterator pipelineStateMappingIterator = objectMapper.readValues(jsonParser, PipelineStateJson.class);
                  List pipelineStateJsons = pipelineStateMappingIterator.readAll();
                  Collections.reverse(pipelineStateJsons);
                  if (fromBeginning) {
                     var14 = BeanHelper.unwrapPipelineStatesNewAPI(pipelineStateJsons);
                     break label43;
                  }

                  int toIndex = pipelineStateJsons.size() > 100 ? 100 : pipelineStateJsons.size();
                  var10 = BeanHelper.unwrapPipelineStatesNewAPI(pipelineStateJsons.subList(0, toIndex));
               } catch (Throwable var12) {
                  try {
                     reader.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }

                  throw var12;
               }

               reader.close();
               return var10;
            }

            reader.close();
            return var14;
         } catch (IOException var13) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0115, new Object[]{pipelineName, rev, var13.toString(), var13});
         }
      } else {
         return Collections.emptyList();
      }
   }

   public void deleteHistory(String pipelineName, String rev) {
      LogUtil.resetRollingFileAppender(pipelineName, rev, "state");
      File[] var3 = this.getHistoryStateFiles(pipelineName, rev);
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         File f = var3[var5];
         if (!f.delete()) {
            LOG.warn("Failed to delete history file " + f);
         }
      }

   }

   private void register(String pipelineName, String rev) {
      LogUtil.registerLogger(pipelineName, rev, "state", this.getPipelineStateHistoryFile(pipelineName, rev).getAbsolutePath(), this.configuration);
   }

   private void persistPipelineState(PipelineState pipelineState) throws PipelineStoreException {
      PipelineStateJson pipelineStateJson = BeanHelper.wrapPipelineState(pipelineState);

      String pipelineString;
      try {
         pipelineString = ObjectMapperFactory.get().writeValueAsString(pipelineStateJson);
      } catch (JsonProcessingException var15) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0210, new Object[]{var15.toString(), var15});
      }

      DataStore dataStore = new DataStore(this.getPipelineStateFile(pipelineState.getPipelineId(), pipelineState.getRev()));

      try {
         OutputStream os = dataStore.getOutputStream();

         try {
            os.write(pipelineString.getBytes());
            dataStore.commit(os);
         } catch (Throwable var16) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var14) {
                  var16.addSuppressed(var14);
               }
            }

            throw var16;
         }

         if (os != null) {
            os.close();
         }
      } catch (IOException var17) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0100, new Object[]{var17.toString(), var17});
      } finally {
         dataStore.release();
      }

      LogUtil.log(pipelineState.getPipelineId(), pipelineState.getRev(), "state", pipelineString);
   }

   private File[] getHistoryStateFiles(String pipelineName, String rev) {
      File pipelineDir = PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, pipelineName, rev);
      File[] errorFiles = pipelineDir.listFiles(new FilenameFilter() {
         public boolean accept(File dir, String name) {
            return name.contains("pipelineStateHistory.json");
         }
      });
      return errorFiles;
   }

   private File getPipelineStateFile(String name, String rev) {
      return new File(PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, name, rev), "pipelineState.json");
   }

   private File getPipelineStateHistoryFile(String name, String rev) {
      return new File(PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, name, rev), "pipelineStateHistory.json");
   }

   private boolean pipelineDirExists(String pipelineName, String rev) {
      return PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, pipelineName, rev).exists();
   }

   private boolean pipelineStateHistoryFileExists(String pipelineName, String rev) {
      return this.getPipelineStateHistoryFile(pipelineName, rev).exists();
   }
}
