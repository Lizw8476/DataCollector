package com.streamsets.pipeline.stage.destination.recordstolocalfilesystem;

import com.google.common.io.CountingOutputStream;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.lib.generator.DataGeneratorFormat;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordsToLocalFileSystemTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(RecordsToLocalFileSystemTarget.class);
   private final String directory;
   private final String uniquePrefix;
   private final String rotationIntervalSecsExpr;
   private final int maxFileSizeMbs;
   private File dir;
   private long rotationMillis;
   private long maxFileSizeBytes;
   private long lastRotation;
   private File activeFile;
   private CountingOutputStream countingOutputStream;
   private DataGeneratorFactory generatorFactory;
   private DataGenerator generator;

   public RecordsToLocalFileSystemTarget(String directory, String uniquePrefix, String rotationIntervalSecs, int maxFileSizeMbs) {
      this.directory = directory;
      this.uniquePrefix = uniquePrefix == null ? "" : uniquePrefix;
      this.rotationIntervalSecsExpr = rotationIntervalSecs;
      this.maxFileSizeMbs = maxFileSizeMbs;
   }

   private ELEval createRotationIntervalSecsEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("rotationIntervalSecs");
   }

   protected List init() {
      List issues = super.init();
      this.dir = new File(this.directory);
      if (!this.dir.exists()) {
         try {
            Files.createDirectories(this.dir.toPath());
         } catch (IOException var7) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "directory", Errors.RECORDFS_08, new Object[]{this.directory, var7.getMessage()}));
         }
      } else if (!this.dir.isDirectory()) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "directory", Errors.RECORDFS_02, new Object[]{this.directory}));
      }

      try {
         ELEval rotationIntervalSecsEvaluator = this.createRotationIntervalSecsEval(this.getContext());
         ((Target.Context)this.getContext()).parseEL(this.rotationIntervalSecsExpr);
         long rotationIntervalSecs = (Long)rotationIntervalSecsEvaluator.eval(((Target.Context)this.getContext()).createELVars(), this.rotationIntervalSecsExpr, Long.class);
         this.rotationMillis = rotationIntervalSecs * 1000L;
         if (this.rotationMillis <= 0L) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "rotationIntervalSecs", Errors.RECORDFS_03, new Object[]{this.rotationIntervalSecsExpr, rotationIntervalSecs}));
         }
      } catch (ELEvalException var6) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "rotationIntervalSecs", Errors.RECORDFS_04, new Object[]{this.rotationIntervalSecsExpr}));
      }

      if (this.maxFileSizeMbs < 0) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FILES.name(), "maxFileSizeMbs", Errors.RECORDFS_00, new Object[]{this.maxFileSizeMbs}));
      }

      this.maxFileSizeBytes = (long)this.maxFileSizeMbs * 1024L * 1024L;
      this.activeFile = (new File(this.dir, "_tmp_" + this.uniquePrefix + ".sdc")).getAbsoluteFile();
      this.generatorFactory = (DataGeneratorFactory)((DataGeneratorFactoryBuilder)(new DataGeneratorFactoryBuilder(this.getContext(), DataGeneratorFormat.SDC_RECORD)).setCharset(StandardCharsets.UTF_8)).build();
      if (issues.isEmpty()) {
         try {
            this.rotate(false);
         } catch (IOException var5) {
            LOG.warn("Could not do rotation on init(): {}", var5.toString(), var5);
            issues.add(((Target.Context)this.getContext()).createConfigIssue(null, null, Errors.RECORDFS_06, new Object[]{this.activeFile, var5.toString()}));
         }
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();

      try {
         for(; it.hasNext(); this.generator.write((Record)it.next())) {
            if (this.generator == null || this.hasToRotate()) {
               this.rotate(true);
            }
         }

         if (this.generator != null) {
            this.generator.flush();
         }

         if (this.hasToRotate()) {
            this.rotate(false);
         }

      } catch (IOException var4) {
         throw new StageException(Errors.RECORDFS_05, new Object[]{this.activeFile, var4.toString(), var4});
      }
   }

   private boolean hasToRotate() {
      return System.currentTimeMillis() - this.lastRotation > this.rotationMillis || this.countingOutputStream != null && this.countingOutputStream.getCount() > this.maxFileSizeBytes;
   }

   private File findFinalName() {
      return (new File(this.dir, this.uniquePrefix + "_" + UUID.randomUUID().toString() + ".sdc")).getAbsoluteFile();
   }

   private void rotate(boolean createNewFile) throws IOException {
      OutputStream outputStream = null;

      try {
         IOUtils.closeQuietly(this.generator);
         this.generator = null;
         if (this.activeFile.exists()) {
            File finalName = this.findFinalName();
            LOG.debug("Rotating '{}' to '{}'", this.activeFile, finalName);
            Files.move(this.activeFile.toPath(), finalName.toPath());
         }

         if (createNewFile) {
            LOG.debug("Creating new '{}'", this.activeFile);
            outputStream = Files.newOutputStream(this.activeFile.toPath());
            if (this.maxFileSizeBytes > 0L) {
               this.countingOutputStream = new CountingOutputStream((OutputStream)outputStream);
               outputStream = this.countingOutputStream;
            }

            this.generator = this.generatorFactory.getGenerator((OutputStream)outputStream);
         }

         this.lastRotation = System.currentTimeMillis();
      } catch (IOException var4) {
         IOUtils.closeQuietly(this.generator);
         this.generator = null;
         IOUtils.closeQuietly(this.countingOutputStream);
         this.countingOutputStream = null;
         IOUtils.closeQuietly((OutputStream)outputStream);
         throw var4;
      }
   }

   public void destroy() {
      try {
         this.rotate(false);
      } catch (IOException var2) {
         LOG.warn("Could not do rotation on destroy(): {}", var2.toString(), var2);
      }

      IOUtils.closeQuietly(this.generator);
      IOUtils.closeQuietly(this.countingOutputStream);
      super.destroy();
   }
}
