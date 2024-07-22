package com.streamsets.datacollector.store.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.execution.*;
import com.streamsets.datacollector.execution.manager.PipelineStateImpl;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.*;
import com.streamsets.datacollector.runner.production.OffsetFileUtil;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.*;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.*;
import com.streamsets.datacollector.util.credential.PipelineCredentialHandler;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.impl.PipelineUtils;
import com.streamsets.pipeline.api.impl.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class FileFragmentStoreTask extends AbstractTask implements FragmentStoreTask {
   private static final Logger LOG = LoggerFactory.getLogger(FileFragmentStoreTask.class);
   private final LockCache lockCache;
   @VisibleForTesting
   static final String REV = "0";
   public static final String INFO_FILE = "info.json";
   public static final String PIPELINE_FILE = "pipeline.json";
   private static final String UI_INFO_FILE = "uiinfo.json";
   public static final String RULES_FILE = "rules.json";
   private static final String STATE = "state";
   private final StageLibraryTask stageLibrary;
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private Path storeDir;
   private Path sampleFragmentsDir;
   private final ObjectMapper json;
   private final PipelineStateStore pipelineStateStore;
   private final ConcurrentMap pipelineToRuleDefinitionMap;
   private final EventListenerManager eventListenerManager;
   private final FragmentCreator fragmentCreator;
   private final PipelineCredentialHandler encryptingCredentialHandler;
   private DirectoryStream.Filter<Path> filterHiddenFiles = (path) -> {
      return !path.getFileName().toString().startsWith(".");
   };

   @Inject
   public FileFragmentStoreTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, StageLibraryTask stageLibrary, PipelineStateStore pipelineStateStore, EventListenerManager eventListenerManager, LockCache lockCache, PipelineCredentialHandler encryptingCredentialHandler, Configuration configuration) {
      super("fileFragmentStore");
      this.stageLibrary = stageLibrary;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.json = ObjectMapperFactory.get();
      this.pipelineToRuleDefinitionMap = new ConcurrentHashMap();
      this.pipelineStateStore = pipelineStateStore;
      this.lockCache = lockCache;
      this.fragmentCreator = new FragmentCreator(stageLibrary.getPipelineFragment(), 2, 2, buildInfo.getVersion(), runtimeInfo.getId(), this::getDefaultTestOriginStageInstance);
      this.eventListenerManager = eventListenerManager;
      this.encryptingCredentialHandler = encryptingCredentialHandler;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   @VisibleForTesting
   Path getStoreDir() {
      return this.storeDir;
   }

   public void registerStateListener(StateEventListener stateListener) {
      this.eventListenerManager.addStateEventListener(stateListener);
   }

   public void initTask() {
      this.storeDir = Paths.get(this.runtimeInfo.getDataDir(), "fragments");
      this.sampleFragmentsDir = Paths.get(this.runtimeInfo.getSamplePipelinesDir());
      if (!Files.exists(this.storeDir, new LinkOption[0])) {
         try {
            Files.createDirectories(this.storeDir);
         } catch (IOException var2) {
            throw new RuntimeException(Utils.format("Could not create directory '{}'", new Object[]{this.storeDir}), var2);
         }
      }

      if (this.pipelineStateStore != null) {
         this.pipelineStateStore.init();
      }

   }

   public void stopTask() {
      if (this.pipelineStateStore != null) {
         this.pipelineStateStore.destroy();
      }

   }

   public Path getPipelineDir(String name) {
      return this.storeDir.resolve(PipelineUtils.escapedPipelineName(name));
   }

   @VisibleForTesting
   private Path getInfoFile(String name) {
      return this.getPipelineDir(name).resolve("info.json");
   }

   private Path getPipelineFile(String name) {
      return this.getPipelineDir(name).resolve("pipeline.json");
   }

   private Path getPipelineUiInfoFile(String name) {
      return this.getPipelineDir(name).resolve("uiinfo.json");
   }

   private Path getRulesFile(String name) {
      return this.getPipelineDir(name).resolve("rules.json");
   }

   public boolean hasFragment(String name) {
      return Files.exists(this.getPipelineDir(name), new LinkOption[0]);
   }

   public PipelineFragmentConfiguration create(String user, String pipelineId, String pipelineTitle, String description, boolean isRemote, boolean draft, Map metadata) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(pipelineId)) {
         if (this.hasFragment(pipelineId)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0201, new Object[]{pipelineId});
         } else {
            if (!draft) {
               try {
                  Files.createDirectory(this.getPipelineDir(pipelineId));
                  Files.createDirectories(PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, pipelineId, "0").toPath());
               } catch (IOException var28) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0202, new Object[]{pipelineId, "mkdir failed", var28});
               }
            }

            PipelineFragmentConfiguration pipeline = this.fragmentCreator.create(user, pipelineId, pipelineTitle, description, new Date());
            if (!draft) {
               DataStore dataStorePipeline = new DataStore(this.getPipelineFile(pipelineId).toFile());
               DataStore dataStoreInfo = new DataStore(this.getInfoFile(pipelineId).toFile());

               try {
                  OutputStream pipelineFile = dataStorePipeline.getOutputStream();

                  try {
                     OutputStream infoFile = dataStoreInfo.getOutputStream();

                     try {
                        this.json.writeValue(pipelineFile, BeanHelper.wrapPipelineFragmentConfiguration(pipeline));
                        dataStorePipeline.commit(pipelineFile);
                        this.json.writeValue(infoFile, BeanHelper.wrapPipelineInfo(pipeline.getInfo()));
                        dataStoreInfo.commit(infoFile);
                     } catch (Throwable var29) {
                        if (infoFile != null) {
                           try {
                              infoFile.close();
                           } catch (Throwable var27) {
                              var29.addSuppressed(var27);
                           }
                        }

                        throw var29;
                     }

                     if (infoFile != null) {
                        infoFile.close();
                     }
                  } catch (Throwable var30) {
                     if (pipelineFile != null) {
                        try {
                           pipelineFile.close();
                        } catch (Throwable var26) {
                           var30.addSuppressed(var26);
                        }
                     }

                     throw var30;
                  }

                  if (pipelineFile != null) {
                     pipelineFile.close();
                  }
               } catch (Exception var31) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0202, new Object[]{pipelineId, var31.toString(), var31});
               } finally {
                  dataStorePipeline.release();
                  dataStoreInfo.release();
               }

               if (this.pipelineStateStore != null) {
                  this.pipelineStateStore.edited(user, pipelineId, "0", ExecutionMode.STANDALONE, isRemote, metadata);
               }
            }

            pipeline.setPipelineInfo(pipeline.getInfo());
            return pipeline;
         }
      }
   }

   private boolean cleanUp(String name) {
      LogUtil.resetRollingFileAppender(name, "0", "state");
      boolean deleted = PipelineDirectoryUtil.deleteAll(this.getPipelineDir(name).toFile());
      deleted &= PipelineDirectoryUtil.deletePipelineDir(this.runtimeInfo, name);
      return deleted;
   }

   public void delete(String name) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.hasFragment(name)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
         } else {
            if (this.pipelineStateStore != null) {
               PipelineState currentState = this.pipelineStateStore.getState(name, "0");
               PipelineStatus pipelineStatus = currentState.getStatus();
               if (pipelineStatus.isActive()) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0208, new Object[]{pipelineStatus});
               }

               Map offset = OffsetFileUtil.getOffsets(this.runtimeInfo, name, "0");
               if (!this.cleanUp(name)) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0203, new Object[]{name});
               }

               PipelineState latestState = new PipelineStateImpl(currentState.getUser(), currentState.getPipelineId(), currentState.getRev(), PipelineStatus.DELETED, "Pipeline is deleted", System.currentTimeMillis(), currentState.getAttributes(), currentState.getExecutionMode(), currentState.getMetrics(), currentState.getRetryAttempt(), currentState.getNextRetryTimeStamp());

               try {
                  if (this.eventListenerManager != null) {
                     this.eventListenerManager.broadcastStateChange(currentState, latestState, null, offset);
                  }
               } catch (Exception var9) {
                  LOG.warn("Cannot set delete event for pipeline");
               }

               this.pipelineStateStore.delete(name, "0");
            }

         }
      }
   }

   public List getFragments() throws PipelineStoreException {
      List pipelineInfoList = new ArrayList();
      List fileNames = new ArrayList();

      try {
         DirectoryStream directoryStream = Files.newDirectoryStream(this.storeDir, this.filterHiddenFiles);

         try {
            Iterator var4 = directoryStream.iterator();

            while(var4.hasNext()) {
               Path path = (Path)var4.next();
               fileNames.add(path.getFileName().toString());
            }
         } catch (Throwable var14) {
            if (directoryStream != null) {
               try {
                  directoryStream.close();
               } catch (Throwable var11) {
                  var14.addSuppressed(var11);
               }
            }

            throw var14;
         }

         if (directoryStream != null) {
            directoryStream.close();
         }
      } catch (IOException var15) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0213, new Object[]{this.storeDir, var15});
      }

      PipelineInfoJson pipelineInfoJsonBean;
      for(Iterator var16 = fileNames.iterator(); var16.hasNext(); pipelineInfoList.add(pipelineInfoJsonBean.getPipelineInfo())) {
         String name = (String)var16.next();
         DataStore dataStoreInfo = new DataStore(this.getInfoFile(name).toFile());
         this.syncPipelineWithPipelineInfoIfNeeded(dataStoreInfo, name);

         try {
            InputStream infoFile = dataStoreInfo.getInputStream();

            try {
               pipelineInfoJsonBean = (PipelineInfoJson)this.json.readValue(infoFile, PipelineInfoJson.class);
            } catch (Throwable var12) {
               if (infoFile != null) {
                  try {
                     infoFile.close();
                  } catch (Throwable var10) {
                     var12.addSuppressed(var10);
                  }
               }

               throw var12;
            }

            if (infoFile != null) {
               infoFile.close();
            }
         } catch (IOException var13) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0206, new Object[]{name, var13});
         }
      }

      return Collections.unmodifiableList(pipelineInfoList);
   }

   private void syncPipelineWithPipelineInfoIfNeeded(DataStore dataStoreInfo, String name) throws PipelineStoreException {
      try {
         boolean syncNeeded = false;
         if (!dataStoreInfo.exists()) {
            syncNeeded = true;
         } else {
            InputStream infoFile = dataStoreInfo.getInputStream();

            try {
               if (dataStoreInfo.isRecovered()) {
                  syncNeeded = true;
               }
            } catch (Throwable var8) {
               if (infoFile != null) {
                  try {
                     infoFile.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (infoFile != null) {
               infoFile.close();
            }
         }

         if (syncNeeded) {
            this.syncPipelineWithPipelineInfo(name);
         }

      } catch (IOException var9) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0206, new Object[]{name, var9});
      }
   }

   private void syncPipelineWithPipelineInfo(String name) throws IOException {
      DataStore dataStorePipeline = new DataStore(this.getPipelineFile(name).toFile());
      InputStream pipelineFile = dataStorePipeline.getInputStream();

      try {
         PipelineConfigurationJson fragmentConfigigBean = (PipelineConfigurationJson)this.json.readValue(pipelineFile, PipelineConfigurationJson.class);
         DataStore dataStoreInfo = new DataStore(this.getInfoFile(name).toFile());

         try {
            OutputStream infoFile = dataStoreInfo.getOutputStream();

            try {
               this.json.writeValue(infoFile, BeanHelper.wrapPipelineInfo(fragmentConfigigBean.getInfo().getPipelineInfo()));
               dataStoreInfo.commit(infoFile);
            } catch (Throwable var17) {
               if (infoFile != null) {
                  try {
                     infoFile.close();
                  } catch (Throwable var16) {
                     var17.addSuppressed(var16);
                  }
               }

               throw var17;
            }

            if (infoFile != null) {
               infoFile.close();
            }
         } finally {
            dataStoreInfo.release();
         }
      } catch (Throwable var19) {
         if (pipelineFile != null) {
            try {
               pipelineFile.close();
            } catch (Throwable var15) {
               var19.addSuppressed(var15);
            }
         }

         throw var19;
      }

      if (pipelineFile != null) {
         pipelineFile.close();
      }

   }

   public PipelineInfo getInfo(String name) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.hasFragment(name)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
         } else {
            DataStore dataStoreInfo = new DataStore(this.getInfoFile(name).toFile());
            this.syncPipelineWithPipelineInfoIfNeeded(dataStoreInfo, name);

            PipelineInfo var6;
            try {
               InputStream infoFile = dataStoreInfo.getInputStream();

               try {
                  PipelineInfoJson pipelineInfoJsonBean = (PipelineInfoJson)this.json.readValue(infoFile, PipelineInfoJson.class);
                  var6 = pipelineInfoJsonBean.getPipelineInfo();
               } catch (Throwable var9) {
                  if (infoFile != null) {
                     try {
                        infoFile.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (infoFile != null) {
                  infoFile.close();
               }
            } catch (Exception var10) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0206, new Object[]{name, var10});
            }

            return var6;
         }
      }
   }


   public PipelineFragmentConfiguration save(String user, String name, String tag, String tagDescription, PipelineFragmentConfiguration fragment, boolean encryptCredentials) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.hasFragment(name)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
         } else {
            PipelineInfo savedInfo = this.getInfo(name);
            if (!savedInfo.getUuid().equals(fragment.getUuid())) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0205, new Object[]{name});
            } else {
               if (this.pipelineStateStore != null) {
                  PipelineStatus pipelineStatus = this.pipelineStateStore.getState(name, tag).getStatus();
                  if (pipelineStatus.isActive()) {
                     throw new PipelineStoreException(ContainerError.CONTAINER_0208, new Object[]{pipelineStatus});
                  }
               }

               UUID uuid = UUID.randomUUID();
               PipelineInfo info = new PipelineInfo(this.getInfo(name), fragment.getTitle(), fragment.getDescription(), new Date(), user, "0", uuid, fragment.isValid(), fragment.getMetadata(), fragment.getInfo().getSdcVersion(), this.runtimeInfo.getId());
               if (encryptCredentials) {
                  this.encryptingCredentialHandler.handleFragmentConfigCredentials(fragment);
               }

               DataStore dataStorePipeline = new DataStore(this.getPipelineFile(name).toFile());
               DataStore dataStoreInfo = new DataStore(this.getInfoFile(name).toFile());

               try {
                  OutputStream pipelineFile = dataStorePipeline.getOutputStream();

                  try {
                     OutputStream infoFile = dataStoreInfo.getOutputStream();

                     try {
                        fragment.setUuid(uuid);
                        fragment.setInfo(info);
                        this.json.writeValue(pipelineFile, BeanHelper.wrapPipelineFragmentConfiguration(fragment));
                        dataStorePipeline.commit(pipelineFile);
                        this.json.writeValue(infoFile, BeanHelper.wrapPipelineInfo(info));
                        dataStoreInfo.commit(infoFile);
                        if (this.pipelineStateStore != null) {
                           List errors = new ArrayList();
                           PipelineBeanCreator.get().createFragment(fragment, errors, null, user, new HashMap());
                           this.pipelineStateStore.edited(user, name, tag, PipelineBeanCreator.get().getExecutionMode(fragment, errors), false, null);
                           fragment.getIssues().addAll(errors);
                        }

                        Map uiInfo = extractUiInfo(fragment);
                        this.saveUiInfo(name, tag, uiInfo);
                     } catch (Throwable var28) {
                        if (infoFile != null) {
                           try {
                              infoFile.close();
                           } catch (Throwable var27) {
                              var28.addSuppressed(var27);
                           }
                        }

                        throw var28;
                     }

                     if (infoFile != null) {
                        infoFile.close();
                     }
                  } catch (Throwable var29) {
                     if (pipelineFile != null) {
                        try {
                           pipelineFile.close();
                        } catch (Throwable var26) {
                           var29.addSuppressed(var26);
                        }
                     }

                     throw var29;
                  }

                  if (pipelineFile != null) {
                     pipelineFile.close();
                  }
               } catch (Exception var30) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0204, new Object[]{name, var30.toString(), var30});
               } finally {
                  dataStorePipeline.release();
                  dataStoreInfo.release();
               }

               fragment.setPipelineInfo(info);
               return fragment;
            }
         }
      }
   }

   public List getHistory(String name) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         return ImmutableList.of(new PipelineRevInfo(this.getInfo(name)));
      }
   }

   public PipelineFragmentConfiguration load(String name, String tagOrRev) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.hasFragment(name)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
         } else {
            DataStore dataStorePipeline = new DataStore(this.getPipelineFile(name).toFile());

            InputStream pipelineFile;
            try {
               boolean syncNeeded = false;
               pipelineFile = dataStorePipeline.getInputStream();

               try {
                  if (dataStorePipeline.isRecovered()) {
                     syncNeeded = true;
                  }
               } catch (Throwable var20) {
                  if (pipelineFile != null) {
                     try {
                        pipelineFile.close();
                     } catch (Throwable var14) {
                        var20.addSuppressed(var14);
                     }
                  }

                  throw var20;
               }

               if (pipelineFile != null) {
                  pipelineFile.close();
               }

               if (syncNeeded) {
                  this.syncPipelineWithPipelineInfo(name);
               }
            } catch (IOException var21) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0206, new Object[]{name, var21.toString(), var21});
            }

            PipelineInfo info = this.getInfo(name);

            PipelineFragmentConfiguration var24;
            try {
               pipelineFile = dataStorePipeline.getInputStream();

               try {
                  PipelineFragmentConfigurationJson fragmentConfigigBean = this.json.readValue(pipelineFile, PipelineFragmentConfigurationJson.class);
                  PipelineFragmentConfiguration pipeline = fragmentConfigigBean.getFragmentConfiguration();
                  pipeline.setPipelineInfo(info);
                  if (Files.exists(this.getPipelineUiInfoFile(name), new LinkOption[0])) {
                     InputStream uiInfoFile = Files.newInputStream(this.getPipelineUiInfoFile(name));

                     try {
                        Map<String, Map> uiInfo = this.json.readValue(uiInfoFile, Map.class);
                        pipeline = this.injectUiInfo(uiInfo, pipeline);
                     } catch (Throwable var17) {
                        if (uiInfoFile != null) {
                           try {
                              uiInfoFile.close();
                           } catch (Throwable var16) {
                              var17.addSuppressed(var16);
                           }
                        }

                        throw var17;
                     }

                     if (uiInfoFile != null) {
                        uiInfoFile.close();
                     }
                  }

                  var24 = pipeline;
               } catch (Throwable var18) {
                  if (pipelineFile != null) {
                     try {
                        pipelineFile.close();
                     } catch (Throwable var15) {
                        var18.addSuppressed(var15);
                     }
                  }

                  throw var18;
               }

               if (pipelineFile != null) {
                  pipelineFile.close();
               }
            } catch (Exception var19) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0206, new Object[]{name, var19.toString(), var19});
            }

            return var24;
         }
      }
   }

   public RuleDefinitions retrieveRules(String name, String tagOrRev) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.pipelineToRuleDefinitionMap.containsKey(this.getPipelineKey(name, tagOrRev))) {
            if (!this.hasFragment(name)) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
            }

            RuleDefinitions ruleDefinitions = null;
            DataStore ds = new DataStore(this.getRulesFile(name).toFile());

            try {
               if (ds.exists()) {
                  InputStream is = ds.getInputStream();

                  try {
                     RuleDefinitionsJson ruleDefinitionsJsonBean = (RuleDefinitionsJson)ObjectMapperFactory.get().readValue(is, RuleDefinitionsJson.class);
                     ruleDefinitions = ruleDefinitionsJsonBean.getRuleDefinitions();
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
               }
            } catch (IOException var12) {
               LOG.debug(ContainerError.CONTAINER_0403.getMessage(), new Object[]{name, var12.toString(), var12});
               ruleDefinitions = null;
            }

            if (ruleDefinitions == null) {
               ruleDefinitions = new RuleDefinitions(3, 3, new ArrayList(), new ArrayList(), new ArrayList(), new ArrayList(), UUID.randomUUID(), this.stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
            }

            this.pipelineToRuleDefinitionMap.put(this.getPipelineKey(name, tagOrRev), ruleDefinitions);
         }

         return (RuleDefinitions)this.pipelineToRuleDefinitionMap.get(this.getPipelineKey(name, tagOrRev));
      }
   }

   public RuleDefinitions storeRules(String fragmentName, String tag, RuleDefinitions ruleDefinitions, boolean draft) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(fragmentName)) {
         UUID savedUuid;
         if (!draft) {
            if (!this.hasFragment(fragmentName)) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{fragmentName});
            }

            if (this.pipelineToRuleDefinitionMap.get(this.getPipelineKey(fragmentName, tag)) != null) {
               savedUuid = ((RuleDefinitions)this.pipelineToRuleDefinitionMap.get(this.getPipelineKey(fragmentName, tag))).getUuid();
               if (!savedUuid.equals(ruleDefinitions.getUuid())) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0205, new Object[]{fragmentName});
               }
            }
         }

         savedUuid = UUID.randomUUID();
         ruleDefinitions.setUuid(savedUuid);
         if (!draft) {
            DataStore dataStore = new DataStore(this.getRulesFile(fragmentName).toFile());

            try {
               OutputStream os = dataStore.getOutputStream();

               try {
                  ObjectMapperFactory.get().writeValue(os, BeanHelper.wrapRuleDefinitions(ruleDefinitions));
                  dataStore.commit(os);
                  this.pipelineToRuleDefinitionMap.put(this.getPipelineKey(fragmentName, tag), ruleDefinitions);
               } catch (Throwable var19) {
                  if (os != null) {
                     try {
                        os.close();
                     } catch (Throwable var18) {
                        var19.addSuppressed(var18);
                     }
                  }

                  throw var19;
               }

               if (os != null) {
                  os.close();
               }
            } catch (IOException var20) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0404, new Object[]{fragmentName, var20.toString(), var20});
            } finally {
               dataStore.release();
            }
         }

         return ruleDefinitions;
      }
   }

   public boolean deleteRules(String name) {
      synchronized(this.lockCache.getLock(name)) {
         this.pipelineToRuleDefinitionMap.remove(this.getPipelineKey(name, "0"));
         if (this.hasFragment(name)) {
            boolean var10000;
            try {
               var10000 = Files.deleteIfExists(this.getRulesFile(name));
            } catch (IOException var5) {
               LOG.error("Exception when deleting rules file", var5);
               return false;
            }

            return var10000;
         } else {
            return false;
         }
      }
   }

   private String getPipelineKey(String fragmentName, String rev) {
      return fragmentName + "$" + rev;
   }

   public void saveUiInfo(String name, String rev, Map uiInfo) throws PipelineStoreException {
      try {
         OutputStream uiInfoFile = Files.newOutputStream(this.getPipelineUiInfoFile(name));

         try {
            this.json.writeValue(uiInfoFile, uiInfo);
         } catch (Throwable var8) {
            if (uiInfoFile != null) {
               try {
                  uiInfoFile.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (uiInfoFile != null) {
            uiInfoFile.close();
         }

      } catch (Exception var9) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0405, new Object[]{name, var9.toString(), var9});
      }
   }

   public PipelineFragmentConfiguration saveMetadata(String user, String name, String rev, Map metadata) throws PipelineException {
      synchronized(this.lockCache.getLock(name)) {
         if (!this.hasFragment(name)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0200, new Object[]{name});
         } else {
            PipelineFragmentConfiguration savedPipeline = this.load(name, rev);
            PipelineInfo savedInfo = this.getInfo(name);
            if (this.pipelineStateStore != null) {
               PipelineStatus pipelineStatus = this.pipelineStateStore.getState(name, rev).getStatus();
               if (pipelineStatus.isActive()) {
                  throw new PipelineStoreException(ContainerError.CONTAINER_0208, new Object[]{pipelineStatus});
               }
            }

            PipelineInfo updatedInfo = new PipelineInfo(this.getInfo(name), savedPipeline.getTitle(), savedPipeline.getDescription(), new Date(), user, "0", savedInfo.getUuid(), savedInfo.isValid(), metadata, this.buildInfo.getVersion(), this.runtimeInfo.getId());
            savedPipeline.setMetadata(metadata);
            savedPipeline.setPipelineInfo(updatedInfo);
            DataStore dataStorePipeline = new DataStore(this.getPipelineFile(name).toFile());
            DataStore dataStoreInfo = new DataStore(this.getInfoFile(name).toFile());

            try {
               OutputStream pipelineFile = dataStorePipeline.getOutputStream();

               try {
                  OutputStream infoFile = dataStoreInfo.getOutputStream();

                  try {
                     this.json.writeValue(pipelineFile, BeanHelper.wrapPipelineFragmentConfiguration(savedPipeline));
                     dataStorePipeline.commit(pipelineFile);
                     this.json.writeValue(infoFile, BeanHelper.wrapPipelineInfo(updatedInfo));
                     dataStoreInfo.commit(infoFile);
                  } catch (Throwable var26) {
                     if (infoFile != null) {
                        try {
                           infoFile.close();
                        } catch (Throwable var25) {
                           var26.addSuppressed(var25);
                        }
                     }

                     throw var26;
                  }

                  if (infoFile != null) {
                     infoFile.close();
                  }
               } catch (Throwable var27) {
                  if (pipelineFile != null) {
                     try {
                        pipelineFile.close();
                     } catch (Throwable var24) {
                        var27.addSuppressed(var24);
                     }
                  }

                  throw var27;
               }

               if (pipelineFile != null) {
                  pipelineFile.close();
               }
            } catch (Exception var28) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0204, new Object[]{name, var28.toString(), var28});
            } finally {
               dataStorePipeline.release();
               dataStoreInfo.release();
            }

            return savedPipeline;
         }
      }
   }

   @VisibleForTesting
   static Map extractUiInfo(PipelineFragmentConfiguration fragmentConfig) {
      Map map = new HashMap();
      map.put(":pipeline:", fragmentConfig.getUiInfo());
      Iterator var2 = fragmentConfig.getStages().iterator();

      while(var2.hasNext()) {
         StageConfiguration stage = (StageConfiguration)var2.next();
         map.put(stage.getInstanceName(), stage.getUiInfo());
      }

      return map;
   }

   private PipelineFragmentConfiguration injectUiInfo(Map uiInfo, PipelineFragmentConfiguration fragmentConfig) {
      fragmentConfig.getUiInfo().clear();
      if (uiInfo.containsKey(":pipeline:")) {
         fragmentConfig.getUiInfo().clear();
         fragmentConfig.getUiInfo().putAll((Map)uiInfo.get(":pipeline:"));
      }

      Iterator var3 = fragmentConfig.getStages().iterator();

      while(var3.hasNext()) {
         StageConfiguration stage = (StageConfiguration)var3.next();
         stage.getUiInfo().clear();
         if (uiInfo.containsKey(stage.getInstanceName())) {
            stage.getUiInfo().clear();
            stage.getUiInfo().putAll((Map)uiInfo.get(stage.getInstanceName()));
         }
      }

      return fragmentConfig;
   }

   public boolean isRemoteFragment(String name, String rev) throws PipelineStoreException {
      Object isRemote = this.pipelineStateStore.getState(name, rev).getAttributes().get("IS_REMOTE_PIPELINE");
      return isRemote != null && (Boolean)isRemote;
   }

   public PipelineFragmentConfiguration createPipelineFragment(String user, String pipelineId, String pipelineTitle, String description, boolean draft) {
      synchronized(this.lockCache.getLock(pipelineId)) {
         Date date = new Date();
         UUID uuid = UUID.randomUUID();
         PipelineInfo info = new PipelineInfo(pipelineId, pipelineTitle, description, date, date, user, user, "0", uuid, false, null, this.buildInfo.getVersion(), this.runtimeInfo.getId());
         PipelineFragmentConfiguration pipelineFragmentConfiguration = new PipelineFragmentConfiguration(uuid, 2, 2, pipelineTitle, pipelineId, pipelineId, description, Collections.emptyList(), Collections.emptyList(), Collections.emptyMap(), this.stageLibrary.getPipelineFragment().getPipelineFragmentDefaultConfigs(), this.getDefaultTestOriginStageInstance());
         pipelineFragmentConfiguration.setPipelineInfo(info);
         return pipelineFragmentConfiguration;
      }
   }

   private StageConfiguration getDefaultTestOriginStageInstance() {
      StageConfiguration testOriginStageInstance = PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-dev-lib", "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource", "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource_TestOriginStage", "Test Origin - ");
      if (testOriginStageInstance != null) {
         testOriginStageInstance.setOutputLanes(ImmutableList.of(testOriginStageInstance.getInstanceName() + "OutputLane1"));
      }

      return testOriginStageInstance;
   }

   private StageConfiguration getDefaultStatsAggrStageInstance() {
      return PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-basic-lib", "com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget", "statsAggregatorStageInstance", "Stats Aggregator -");
   }

   private StageConfiguration getDefaultErrorStageInstance() {
      return PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-basic-lib", "com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget", "errorStageStageInstance", "Error -");
   }

   public List getSampleFragments() throws PipelineStoreException {
      if (this.sampleFragmentsDir != null && Files.exists(this.sampleFragmentsDir, new LinkOption[0])) {
         List pipelineInfoList = new ArrayList();
         List fileNames = new ArrayList();

         try {
            DirectoryStream directoryStream = Files.newDirectoryStream(this.sampleFragmentsDir, this.filterHiddenFiles);

            try {
               Iterator var4 = directoryStream.iterator();

               while(var4.hasNext()) {
                  Path path = (Path)var4.next();
                  fileNames.add(path);
               }
            } catch (Throwable var14) {
               if (directoryStream != null) {
                  try {
                     directoryStream.close();
                  } catch (Throwable var11) {
                     var14.addSuppressed(var11);
                  }
               }

               throw var14;
            }

            if (directoryStream != null) {
               directoryStream.close();
            }
         } catch (IOException var15) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0213, new Object[]{this.sampleFragmentsDir, var15});
         }

         Iterator var16 = fileNames.iterator();

         while(var16.hasNext()) {
            Path fileName = (Path)var16.next();
            DataStore dataStoreInfo = new DataStore(fileName.toFile());

            try {
               InputStream pipelineEnvelopeFile = dataStoreInfo.getInputStream();

               try {
                  PipelineEnvelopeJson pipelineEnvelopeJson = (PipelineEnvelopeJson)this.json.readValue(pipelineEnvelopeFile, PipelineEnvelopeJson.class);
                  PipelineInfo pipelineInfo = BeanHelper.unwrapPipelineInfo(pipelineEnvelopeJson.getPipelineConfig().getInfo());
                  pipelineInfo.setPipelineId(fileName.getFileName().toString().replace(".json", ""));
                  pipelineInfoList.add(pipelineInfo);
               } catch (Throwable var12) {
                  if (pipelineEnvelopeFile != null) {
                     try {
                        pipelineEnvelopeFile.close();
                     } catch (Throwable var10) {
                        var12.addSuppressed(var10);
                     }
                  }

                  throw var12;
               }

               if (pipelineEnvelopeFile != null) {
                  pipelineEnvelopeFile.close();
               }
            } catch (IOException var13) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0216, new Object[]{fileName, var13});
            }
         }

         return Collections.unmodifiableList(pipelineInfoList);
      } else {
         return Collections.emptyList();
      }
   }

   @Override
   public PipelineFragmentEnvelopeJson loadSampleFragment(String var1) throws PipelineException {
      return null;
   }

   public PipelineEnvelopeJson loadSamplePipeline(String samplePipelineId) throws PipelineStoreException {
      synchronized(this.lockCache.getLock(samplePipelineId)) {
         if (!this.hasSamplePipeline(samplePipelineId)) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0215, new Object[]{samplePipelineId});
         } else {
            DataStore dataStorePipeline = new DataStore(this.getSamplePipelineFile(samplePipelineId).toFile());

            PipelineEnvelopeJson var5;
            try {
               InputStream pipelineFile = dataStorePipeline.getInputStream();

               try {
                  var5 = (PipelineEnvelopeJson)this.json.readValue(pipelineFile, PipelineEnvelopeJson.class);
               } catch (Throwable var9) {
                  if (pipelineFile != null) {
                     try {
                        pipelineFile.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (pipelineFile != null) {
                  pipelineFile.close();
               }
            } catch (Exception var10) {
               throw new PipelineStoreException(ContainerError.CONTAINER_0216, new Object[]{samplePipelineId, var10.toString(), var10});
            }

            return var5;
         }
      }
   }

   public boolean hasSamplePipeline(String pipelineId) {
      return this.sampleFragmentsDir != null && Files.exists(this.getSamplePipelineFile(pipelineId), new LinkOption[0]);
   }

   public Path getSamplePipelineFile(String pipelineId) {
      return this.sampleFragmentsDir.resolve(pipelineId + ".json");
   }
}
