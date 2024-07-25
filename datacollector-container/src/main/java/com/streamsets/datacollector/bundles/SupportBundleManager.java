package com.streamsets.datacollector.bundles;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.io.Files;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.commons.lang3.ArrayUtils;
import org.cloudera.log4j.redactor.StringRedactor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SupportBundleManager extends AbstractTask implements BundleContext {
   private static final Logger LOG = LoggerFactory.getLogger(SupportBundleManager.class);
   private final ExecutorService executor;
   private final Configuration configuration;
   private final PipelineStoreTask pipelineStore;
   private final FragmentStoreTask fragmentStore;
   private final PipelineStateStore stateStore;
   private final SnapshotStore snapshotStore;
   private final BlobStoreTask blobStore;
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final StatsCollector statsCollector;
   private LinkedHashMap<BundleContentGeneratorDefinition, BundleContentGenerator> generators;
   private StringRedactor redactor;

   @Inject
   public SupportBundleManager(@Named("supportBundleExecutor") SafeScheduledExecutorService executor, Configuration configuration, PipelineStoreTask pipelineStore, FragmentStoreTask fragmentStore, PipelineStateStore stateStore, SnapshotStore snapshotStore, BlobStoreTask blobStore, RuntimeInfo runtimeInfo, BuildInfo buildInfo, StatsCollector statsCollector) {
      super("Support Bundle Manager");
      this.executor = executor;
      this.configuration = configuration;
      this.pipelineStore = pipelineStore;
      this.fragmentStore = fragmentStore;
      this.stateStore = stateStore;
      this.snapshotStore = snapshotStore;
      this.blobStore = blobStore;
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.statsCollector = statsCollector;
   }

   protected void initTask() {
      Set ids = new HashSet();
      this.generators = new LinkedHashMap();

      try {
         InputStream generatorResource = Thread.currentThread().getContextClassLoader().getResourceAsStream("support-bundle-list");
         BufferedReader reader = new BufferedReader(new InputStreamReader(generatorResource));

         label53:
         while(true) {
            while(true) {
               String className;
               if ((className = reader.readLine()) == null) {
                  break label53;
               }

               Class bundleClass = Class.forName(className);
               BundleContentGeneratorDef def = (BundleContentGeneratorDef)bundleClass.getAnnotation(BundleContentGeneratorDef.class);
               if (def == null) {
                  LOG.error("Bundle creator class {} is missing required annotation", bundleClass.getName());
               } else {
                  String id = bundleClass.getSimpleName();
                  if (!def.id().isEmpty()) {
                     id = def.id();
                  }

                  if (ids.contains(id)) {
                     LOG.error("Ignoring duplicate id {} for generator {}.", id, bundleClass.getName());
                  } else {
                     ids.add(id);

                     BundleContentGenerator generator;
                     try {
                        LOG.debug("Generating new instance of {}", bundleClass.getName());
                        generator = (BundleContentGenerator)bundleClass.newInstance();
                     } catch (Throwable var12) {
                        LOG.error("Can't create instance of {}", bundleClass.getName(), var12);
                        continue;
                     }

                     try {
                        LOG.debug("Initializing generator {}", bundleClass.getName());
                        generator.init(this);
                     } catch (Throwable var11) {
                        LOG.error("Can't initialize generator {}", bundleClass.getName(), var11);
                        continue;
                     }

                     BundleContentGeneratorDefinition definition = new BundleContentGeneratorDefinition(bundleClass, def.name(), id, def.description(), def.version(), def.enabledByDefault(), def.order());
                     this.generators.put(definition, generator);
                  }
               }
            }
         }
      } catch (Exception var13) {
         LOG.error("Was not able to initialize support bundle generator classes.", var13);
      }

      this.generators = (LinkedHashMap)this.generators.entrySet().stream().sorted(Comparator.comparingInt((a) -> {
         return ((BundleContentGeneratorDefinition)a.getKey()).getOrder();
      })).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> {
         return b;
      }, LinkedHashMap::new));

      try {
         this.redactor = StringRedactor.createFromJsonFile(this.runtimeInfo.getConfigDir() + "/" + "support-bundle-redactor.json");
      } catch (IOException var10) {
         LOG.error("Can't load redactor configuration, bundles will not be redacted", var10);
         this.redactor = StringRedactor.createEmpty();
      }

   }

   protected void stopTask() {
      LOG.info("Stopping Support Bundle Manager");
      Iterator var1 = this.generators.entrySet().iterator();

      while(var1.hasNext()) {
         Map.Entry entry = (Map.Entry)var1.next();
         String generatorId = ((BundleContentGeneratorDefinition)entry.getKey()).getId();

         try {
            LOG.debug("Destroying generator {}", generatorId);
            ((BundleContentGenerator)entry.getValue()).destroy(this);
         } catch (Throwable var5) {
            LOG.error("Can't destroy generator {}", generatorId, var5);
         }
      }

   }

   public List<BundleContentGeneratorDefinition> getContentDefinitions() {
      return new ArrayList(this.generators.keySet());
   }

   public SupportBundle generateNewBundle(List generatorNames, BundleType bundleType) throws IOException {
      PipedInputStream inputStream = new PipedInputStream();
      PipedOutputStream outputStream = new PipedOutputStream();
      inputStream.connect(outputStream);
      ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream);
      this.executor.submit(() -> {
         this.generateNewBundleInternal(generatorNames, bundleType, zipOutputStream);
      });
      String bundleName = this.generateBundleName(bundleType);
      String bundleKey = this.generateBundleDate(bundleType) + "/" + bundleName;
      return new SupportBundle(bundleKey, bundleName, inputStream);
   }

   private String getCustomerId() {
      File customerIdFile = new File(this.runtimeInfo.getDataDir(), "customer.id");
      if (!customerIdFile.exists()) {
         return "";
      } else {
         try {
            return Files.readFirstLine(customerIdFile, StandardCharsets.UTF_8).trim();
         } catch (IOException var3) {
            throw new RuntimeException(Utils.format("Could not read customer ID file '{}': {}", new Object[]{customerIdFile, var3.toString()}), var3);
         }
      }
   }

   private String generateBundleDate(BundleType bundleType) {
      SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
      return bundleType.getPathPrefix() + dateFormat.format(new Date());
   }

   private String generateBundleName(BundleType bundle) {
      SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss");
      StringBuilder builder = new StringBuilder(bundle.getNamePrefix());
      if (bundle.isAnonymizeMetadata()) {
         builder.append(UUID.randomUUID().toString());
      } else {
         builder.append(this.getCustomerId());
         builder.append("_");
         builder.append(this.runtimeInfo.getId());
      }

      builder.append("_");
      builder.append(dateFormat.format(new Date()));
      builder.append(".zip");
      return builder.toString();
   }

   private void generateNewBundleInternal(List generatorNames, BundleType bundleType, ZipOutputStream zipStream) {
      try {
         Properties runGenerators = new Properties();
         Properties failedGenerators = new Properties();
         Iterator var6 = this.generators.entrySet().iterator();

         while(true) {
            BundleContentGeneratorDefinition definition;
            BundleContentGenerator generator;
            while(true) {
               if (!var6.hasNext()) {
                  zipStream.putNextEntry(new ZipEntry("generators.properties"));
                  runGenerators.store(zipStream, "");
                  zipStream.closeEntry();
                  zipStream.putNextEntry(new ZipEntry("failed_generators.properties"));
                  failedGenerators.store(zipStream, "");
                  zipStream.closeEntry();
                  if (!bundleType.isAnonymizeMetadata()) {
                     zipStream.putNextEntry(new ZipEntry("metadata.properties"));
                     this.getMetadata(bundleType).store(zipStream, "");
                     zipStream.closeEntry();
                  }

                  return;
               }

               Map.Entry entry = (Map.Entry)var6.next();
               definition = (BundleContentGeneratorDefinition)entry.getKey();
               generator = (BundleContentGenerator)entry.getValue();
               if (generatorNames.isEmpty()) {
                  if (!definition.isEnabledByDefault()) {
                     continue;
                  }
               } else if (!generatorNames.contains(definition.getId())) {
                  continue;
               }
               break;
            }

            BundleWriterImpl writer = new BundleWriterImpl(definition.getKlass().getName(), this.redactor, zipStream);

            try {
               LOG.debug("Generating content with {} generator", definition.getKlass().getName());
               generator.generateContent(this, writer);
               runGenerators.put(definition.getKlass().getName(), String.valueOf(definition.getVersion()));
            } catch (Throwable var21) {
               LOG.error("Generator {} failed", definition.getName(), var21);
               failedGenerators.put(definition.getKlass().getName(), String.valueOf(definition.getVersion()));
               writer.ensureEndOfFile();
            }
         }
      } catch (Exception var22) {
         LOG.error("Failed to generate resource bundle", var22);
      } finally {
         try {
            zipStream.close();
         } catch (IOException var20) {
            LOG.error("Failed to finish generating the bundle", var20);
         }

      }

   }

   private Properties getMetadata(BundleType bundleType) {
      Properties metadata = new Properties();
      metadata.put("version", "1");
      metadata.put("sdc.version", this.buildInfo.getVersion());
      metadata.put("sdc.id", this.runtimeInfo.getId());
      metadata.put("sdc.acl.enabled", String.valueOf(this.runtimeInfo.isAclEnabled()));
      metadata.put("customer.id", this.getCustomerId());
      metadata.put("bundle.type", bundleType.getTag());
      return metadata;
   }

   public Configuration getConfiguration() {
      return this.configuration;
   }

   public BuildInfo getBuildInfo() {
      return this.buildInfo;
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   public PipelineStoreTask getPipelineStore() {
      return this.pipelineStore;
   }

   public FragmentStoreTask getFragmentStore() {
      return this.fragmentStore;
   }

   public PipelineStateStore getPipelineStateStore() {
      return this.stateStore;
   }

   public SnapshotStore getSnapshotStore() {
      return this.snapshotStore;
   }

   public BlobStoreTask getBlobStore() {
      return this.blobStore;
   }

   public StatsCollector getStatsCollector() {
      return this.statsCollector;
   }

   private static class BundleWriterImpl implements BundleWriter {
      private boolean insideFile;
      private final String prefix;
      private final StringRedactor redactor;
      private final ZipOutputStream zipOutputStream;

      public BundleWriterImpl(String prefix, StringRedactor redactor, ZipOutputStream outputStream) {
         this.prefix = prefix + File.separator;
         this.redactor = redactor;
         this.zipOutputStream = outputStream;
         this.insideFile = false;
      }

      public void markStartOfFile(String name) throws IOException {
         this.zipOutputStream.putNextEntry(new ZipEntry(this.prefix + name));
         this.insideFile = true;
      }

      public void markEndOfFile() throws IOException {
         this.zipOutputStream.closeEntry();
         this.insideFile = false;
      }

      public void ensureEndOfFile() throws IOException {
         if (this.insideFile) {
            this.markEndOfFile();
         }

      }

      public void writeInternal(String string, boolean ln) throws IOException {
         this.zipOutputStream.write(this.redactor.redact(string).getBytes());
         if (ln) {
            this.zipOutputStream.write(10);
         }

      }

      public void write(String str) throws IOException {
         this.writeInternal(str, false);
      }

      public void writeLn(String str) throws IOException {
         this.writeInternal(str, true);
      }

      public void write(String fileName, Properties properties) throws IOException {
         this.markStartOfFile(fileName);
         Iterator var3 = properties.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry entry = (Map.Entry)var3.next();
            String key = (String)entry.getKey();
            String value = (String)entry.getValue();
            this.writeLn(Utils.format("{}={}", new Object[]{key, value}));
         }

         this.markEndOfFile();
      }

      public void write(String fileName, InputStream inputStream) throws IOException {
         BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

         try {
            this.copyReader(reader, fileName, 0L);
         } catch (Throwable var7) {
            try {
               reader.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         reader.close();
      }

      public void write(String dir, Path path) throws IOException {
         this.write(dir, path, 0L);
      }

      public void write(String dir, Path path, long startOffset) throws IOException {
         if (java.nio.file.Files.exists(path, new LinkOption[0])) {
            BufferedReader reader = java.nio.file.Files.newBufferedReader(path);

            try {
               this.copyReader(reader, dir + "/" + path.getFileName(), startOffset);
            } catch (Throwable var9) {
               if (reader != null) {
                  try {
                     reader.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (reader != null) {
               reader.close();
            }

         }
      }

      public void writeJson(String fileName, Object object) throws IOException {
         ObjectMapper objectMapper = ObjectMapperFactory.get();
         this.markStartOfFile(fileName);
         this.write(objectMapper.writeValueAsString(object));
         this.markEndOfFile();
      }

      public JsonGenerator createGenerator(String fileName) throws IOException {
         this.markStartOfFile(fileName);
         return (new JsonFactory()).createGenerator(new JsonGeneratorOutputStream(this.zipOutputStream, this.redactor));
      }

      private void copyReader(BufferedReader reader, String path, long startOffset) throws IOException {
         this.markStartOfFile(path);
         if (startOffset > 0L) {
            reader.skip(startOffset);
         }

         String line = null;

         while((line = reader.readLine()) != null) {
            this.writeLn(line);
         }

         this.markEndOfFile();
      }
   }

   private static class JsonGeneratorOutputStream extends OutputStream {
      private final ArrayList bytes = new ArrayList();
      private final ZipOutputStream zipOutputStream;
      private final StringRedactor redactor;

      public JsonGeneratorOutputStream(ZipOutputStream stream, StringRedactor redactor) {
         this.zipOutputStream = stream;
         this.redactor = redactor;
      }

      public void write(int b) throws IOException {
         this.bytes.add((byte)b);
         if (b == 10) {
            this.writeOut();
         }

      }

      private void writeOut() throws IOException {
         byte[] byteLine = ArrayUtils.toPrimitive((Byte[])this.bytes.toArray(new Byte[this.bytes.size()]));
         String string = new String(byteLine, Charset.defaultCharset());
         this.zipOutputStream.write(this.redactor.redact(string).getBytes());
         this.bytes.clear();
      }

      public void close() throws IOException {
         this.writeOut();
      }
   }
}
