package com.streamsets.datacollector.antennadoctor.storage;

import com.google.common.io.Resources;
import com.streamsets.datacollector.antennadoctor.bean.AntennaDoctorRepositoryManifestBean;
import com.streamsets.datacollector.antennadoctor.bean.AntennaDoctorRepositoryUpdateBean;
import com.streamsets.datacollector.antennadoctor.bean.AntennaDoctorRuleBean;
import com.streamsets.datacollector.antennadoctor.bean.AntennaDoctorStorageBean;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.Response;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AntennaDoctorStorage extends AbstractTask {
   private static final Logger LOG = LoggerFactory.getLogger(AntennaDoctorStorage.class);
   private final NewRulesDelegate delegate;
   private final Path repositoryDirectory;
   private final BuildInfo buildInfo;
   private final String productName;
   private final Configuration configuration;
   private ExecutorService executorService;
   private OverrideFileRunnable overrideRunnable;
   private UpdateRunnable updateRunnable;
   private Future future;

   public AntennaDoctorStorage(String productName, BuildInfo buildInfo, Configuration configuration, String dataDir, NewRulesDelegate delegate) {
      super("Antenna Doctor Storage");
      this.productName = productName;
      this.buildInfo = buildInfo;
      this.configuration = configuration;
      this.delegate = delegate;
      this.repositoryDirectory = Paths.get(dataDir, "antennadoctor");
   }

   protected void initTask() {
      LOG.info("Repository location: {}", this.repositoryDirectory);

      try {
         if (!Files.exists(this.repositoryDirectory, new LinkOption[0])) {
            Files.createDirectories(this.repositoryDirectory);
         }

         Path store = this.repositoryDirectory.resolve("antenna-doctor-rules.json");
         if (!Files.exists(store, new LinkOption[0])) {
            OutputStream stream = Files.newOutputStream(store);

            try {
               Resources.copy(Resources.getResource(AntennaDoctorStorage.class, "antenna-doctor-rules.json"), stream);
            } catch (Throwable var6) {
               if (stream != null) {
                  try {
                     stream.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (stream != null) {
               stream.close();
            }
         }
      } catch (IOException var7) {
         LOG.error("Cant initialize repository: {}", var7.getMessage(), var7);
         return;
      }

      if (this.configuration.get("antennadoctor.override.enable", false)) {
         LOG.info("Enabling polling of {} to override the rule database", "antenna-doctor-override.json");
         this.executorService = Executors.newSingleThreadExecutor();
         this.overrideRunnable = new OverrideFileRunnable();
         this.future = this.executorService.submit(this.overrideRunnable);
      }

      if (this.configuration.get("antennadoctor.update.enable", true)) {
         if (this.overrideRunnable != null) {
            LOG.info("Using override, not starting update thread.");
         } else {
            this.executorService = Executors.newSingleThreadScheduledExecutor();
            this.updateRunnable = new UpdateRunnable();
            this.future = ((ScheduledExecutorService)this.executorService).scheduleAtFixedRate(this.updateRunnable, (long)this.configuration.get("antennadoctor.update.delay", 5), (long)this.configuration.get("antennadoctor.update.period", 720), TimeUnit.MINUTES);
         }
      }

      this.delegate.loadNewRules(this.loadRules());
   }

   protected void stopTask() {
      if (this.overrideRunnable != null) {
         this.overrideRunnable.isStopped = true;
      }

      if (this.future != null) {
         try {
            this.future.cancel(true);
            this.future.get();
         } catch (Throwable var3) {
            LOG.debug("Error when stopping override file thread", var3);
         }
      }

      if (this.executorService != null) {
         try {
            this.executorService.shutdownNow();
         } catch (Throwable var2) {
            LOG.debug("Error when stopping override file service", var2);
         }
      }

   }

   private List loadRules() {
      Path database = this.repositoryDirectory.resolve(this.overrideRunnable == null ? "antenna-doctor-rules.json" : "antenna-doctor-override.json");
      LOG.trace("Loading rules from: {}", database);

      try {
         InputStream inputStream = Files.newInputStream(database);

         List var4;
         label55: {
            try {
               AntennaDoctorStorageBean storageBean = (AntennaDoctorStorageBean)ObjectMapperFactory.get().readValue(inputStream, AntennaDoctorStorageBean.class);
               if (storageBean.getSchemaVersion() != 1) {
                  LOG.error("Ignoring the knowledge base file since it has incompatible schema version ({} versus expected {})", storageBean.getSchemaVersion(), 1);
                  var4 = Collections.emptyList();
                  break label55;
               }

               var4 = storageBean.getRules();
            } catch (Throwable var6) {
               if (inputStream != null) {
                  try {
                     inputStream.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (inputStream != null) {
               inputStream.close();
            }

            return var4;
         }

         if (inputStream != null) {
            inputStream.close();
         }

         return var4;
      } catch (Throwable var7) {
         LOG.error("Can't load knowledge base from {}: ", database.getFileName().toString(), var7);
         return Collections.emptyList();
      }
   }

   public interface NewRulesDelegate {
      void loadNewRules(List var1);
   }

   private class OverrideFileRunnable implements Runnable {
      boolean isStopped;

      private OverrideFileRunnable() {
         this.isStopped = false;
      }

      public void run() {
         AntennaDoctorStorage.LOG.debug("Starting scanner thread watching for changes in {}", "antenna-doctor-override.json");
         Thread.currentThread().setName("Antenna Doctor Override Scanner Thread");

         try {
            WatchService watcher = FileSystems.getDefault().newWatchService();

            try {
               AntennaDoctorStorage.this.repositoryDirectory.register(watcher, StandardWatchEventKinds.ENTRY_MODIFY);

               label201:
               while(true) {
                  WatchKey key;
                  do {
                     while(true) {
                        if (this.isStopped) {
                           break label201;
                        }

                        try {
                           key = watcher.poll(1L, TimeUnit.SECONDS);
                           break;
                        } catch (InterruptedException var22) {
                           AntennaDoctorStorage.LOG.debug("Recovering from interruption", var22);
                        }
                     }
                  } while(key == null);

                  try {
                     Iterator var3 = key.pollEvents().iterator();

                     while(var3.hasNext()) {
                        WatchEvent event = (WatchEvent)var3.next();
                        WatchEvent.Kind kind = event.kind();
                        if (kind == StandardWatchEventKinds.ENTRY_MODIFY && ((Path)event.context()).toString().equals("antenna-doctor-override.json")) {
                           AntennaDoctorStorage.this.delegate.loadNewRules(AntennaDoctorStorage.this.loadRules());
                        }
                     }
                  } finally {
                     key.reset();
                  }
               }
            } catch (Throwable var24) {
               if (watcher != null) {
                  try {
                     watcher.close();
                  } catch (Throwable var21) {
                     var24.addSuppressed(var21);
                  }
               }

               throw var24;
            }

            if (watcher != null) {
               watcher.close();
            }
         } catch (Throwable var25) {
            AntennaDoctorStorage.LOG.error("Issue when stopping the override scan thread", var25);
         } finally {
            AntennaDoctorStorage.LOG.info("Stopping scanner thread for changes to {} file", "antenna-doctor-override.json");
         }

      }

      // $FF: synthetic method
      OverrideFileRunnable(Object x1) {
         this();
      }
   }

   private class UpdateRunnable implements Runnable {
      private UpdateRunnable() {
      }

      public void run() {
         String repoURL = AntennaDoctorStorage.this.configuration.get("antennadoctor.update.url", "https://antenna.streamsets.com") + "/" + AntennaDoctorStorage.this.productName + "/" + 1 + "/";
         boolean changedApplied = false;

         try {
            AntennaDoctorStorage.LOG.info("Downloading updates from: {}", repoURL);
            Response response = ClientBuilder.newClient().target(repoURL + "manifest.json").queryParam("version", new Object[]{AntennaDoctorStorage.this.buildInfo.getVersion()}).request().get();

            AntennaDoctorRepositoryManifestBean manifestBean;
            label183: {
               try {
                  manifestBean = (AntennaDoctorRepositoryManifestBean)ObjectMapperFactory.get().readValue((InputStream)response.readEntity(InputStream.class), AntennaDoctorRepositoryManifestBean.class);
                  if (manifestBean.getSchemaVersion() == 1) {
                     break label183;
                  }

                  AntennaDoctorStorage.LOG.error("Ignoring remote knowledge base repository as it has incompatible schema version ({} versus expected {})", manifestBean.getSchemaVersion(), 1);
               } catch (Throwable var26) {
                  if (response != null) {
                     try {
                        response.close();
                     } catch (Throwable var19) {
                        var26.addSuppressed(var19);
                     }
                  }

                  throw var26;
               }

               if (response != null) {
                  response.close();
               }

               return;
            }

            if (response != null) {
               response.close();
            }

            AntennaDoctorStorage.LOG.debug("Base version in remote server is {}", manifestBean.getBaseVersion());
            InputStream stream = Files.newInputStream(AntennaDoctorStorage.this.repositoryDirectory.resolve("antenna-doctor-rules.json"));

            AntennaDoctorStorageBean currentStore;
            try {
               currentStore = (AntennaDoctorStorageBean)ObjectMapperFactory.get().readValue(stream, AntennaDoctorStorageBean.class);
            } catch (Throwable var25) {
               if (stream != null) {
                  try {
                     stream.close();
                  } catch (Throwable var18) {
                     var25.addSuppressed(var18);
                  }
               }

               throw var25;
            }

            if (stream != null) {
               stream.close();
            }

            if (!currentStore.getBaseVersion().equals(manifestBean.getBaseVersion())) {
               AntennaDoctorStorage.LOG.info("Current base version ({}) is different then remote repo base version ({}), downloading remote version", currentStore.getBaseVersion(), manifestBean.getBaseVersion());
               Response responsex = ClientBuilder.newClient().target(repoURL + manifestBean.getBaseVersion() + ".json.gz").request().get();

               try {
                  InputStream gzipStream = new GzipCompressorInputStream((InputStream)responsex.readEntity(InputStream.class));

                  try {
                     currentStore = (AntennaDoctorStorageBean)ObjectMapperFactory.get().readValue(gzipStream, AntennaDoctorStorageBean.class);
                  } catch (Throwable var21) {
                     try {
                        gzipStream.close();
                     } catch (Throwable var17) {
                        var21.addSuppressed(var17);
                     }

                     throw var21;
                  }

                  gzipStream.close();
                  currentStore.setBaseVersion(manifestBean.getBaseVersion());
                  currentStore.setUpdates(new LinkedList());
                  changedApplied = true;
               } catch (Throwable var24) {
                  if (responsex != null) {
                     try {
                        responsex.close();
                     } catch (Throwable var16) {
                        var24.addSuppressed(var16);
                     }
                  }

                  throw var24;
               }

               if (responsex != null) {
                  responsex.close();
               }
            } else {
               AntennaDoctorStorage.LOG.debug("Current version {} matches server version", currentStore.getBaseVersion());
            }

            Map ruleMap = (Map)currentStore.getRules().stream().collect(Collectors.toMap(AntennaDoctorRuleBean::getUuid, (i) -> {
               return i;
            }));
            Iterator var31 = manifestBean.getUpdates().iterator();

            while(var31.hasNext()) {
               String update = (String)var31.next();
               if (currentStore.getUpdates().contains(update)) {
                  AntennaDoctorStorage.LOG.debug("Update {} already applied", update);
               } else {
                  AntennaDoctorStorage.LOG.debug("Downloading update {} ", update);
                  Response responsexx = ClientBuilder.newClient().target(repoURL + update + ".json.gz").request().get();

                  AntennaDoctorRepositoryUpdateBean updateBean;
                  try {
                     InputStream gzipStreamx = new GzipCompressorInputStream((InputStream)responsexx.readEntity(InputStream.class));

                     try {
                        updateBean = (AntennaDoctorRepositoryUpdateBean)ObjectMapperFactory.get().readValue(gzipStreamx, AntennaDoctorRepositoryUpdateBean.class);
                     } catch (Throwable var20) {
                        try {
                           gzipStreamx.close();
                        } catch (Throwable var15) {
                           var20.addSuppressed(var15);
                        }

                        throw var20;
                     }

                     gzipStreamx.close();
                  } catch (Throwable var23) {
                     if (responsexx != null) {
                        try {
                           responsexx.close();
                        } catch (Throwable var14) {
                           var23.addSuppressed(var14);
                        }
                     }

                     throw var23;
                  }

                  if (responsexx != null) {
                     responsexx.close();
                  }

                  updateBean.getUpdates().forEach((r) -> {
                     ruleMap.put(r.getUuid(), r);
                  });
                  List var10000 = updateBean.getDeletes();
                  Objects.requireNonNull(ruleMap);
                  var10000.forEach(ruleMap::remove);
                  currentStore.getUpdates().add(update);
                  AntennaDoctorStorage.LOG.debug("Update {} successfully applied", update);
                  changedApplied = true;
               }
            }

            if (changedApplied) {
               AntennaDoctorStorage.LOG.info("Applied new changes");
               currentStore.setRules(new ArrayList(ruleMap.values()));
               OutputStream outputStream = Files.newOutputStream(AntennaDoctorStorage.this.repositoryDirectory.resolve("antenna-doctor-rules.json"));

               try {
                  ObjectMapperFactory.get().writeValue(outputStream, currentStore);
               } catch (Throwable var22) {
                  if (outputStream != null) {
                     try {
                        outputStream.close();
                     } catch (Throwable var13) {
                        var22.addSuppressed(var13);
                     }
                  }

                  throw var22;
               }

               if (outputStream != null) {
                  outputStream.close();
               }

               AntennaDoctorStorage.this.delegate.loadNewRules(currentStore.getRules());
            } else {
               AntennaDoctorStorage.LOG.info("No new changes");
            }
         } catch (Throwable var27) {
            AntennaDoctorStorage.LOG.error("Failed to retrieve updates: {}", var27.getMessage(), var27);
         }

      }

      // $FF: synthetic method
      UpdateRunnable(Object x1) {
         this();
      }
   }
}
