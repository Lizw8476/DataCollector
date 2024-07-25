package com.streamsets.stage.config;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.utils.ByRefByteArrayOutputStream;
import com.streamsets.stage.config.utils.FormatSerializer;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class StageFileAccessor implements StageFilePurger {
   public static final String AVRO_LOCAL_TEMP_DIR = "temporary-files/";
   private final DataConfigs dataConfigs;
   private final StageConfigs stageConfigs;
   private static final Logger LOG = LoggerFactory.getLogger(StageFileAccessor.class);

   protected StageFileAccessor(DataConfigs dataConfigs, StageConfigs stageConfigs) {
      this.dataConfigs = dataConfigs;
      this.stageConfigs = stageConfigs;
   }

   protected DataConfigs getDataConfigs() {
      return this.dataConfigs;
   }

   protected StageConfigs getStageConfig() {
      return this.stageConfigs;
   }

   public String getBaseName() {
      return String.format("%s-%s", this.stageConfigs.getFilePrefix(), UUID.randomUUID());
   }

   protected String getFileName() {
      return String.format("%s.%s%s", this.getBaseName(), this.dataConfigs.getFileFormat().name().toLowerCase(), this.stageConfigs.isCompressed() ? ".gz" : "");
   }

   public String write(List records) throws StageException {
      ByRefByteArrayOutputStream byteArrayOutputStream = new ByRefByteArrayOutputStream();
      FormatSerializer.serialize(records, byteArrayOutputStream, this.dataConfigs, this.stageConfigs);
      return this.upload(this.getFileName(), byteArrayOutputStream.getInternalBuffer(), 0, byteArrayOutputStream.size());
   }

   public File read(String stagePath) throws StageException {
      return this.download(stagePath);
   }

   protected abstract String upload(String var1, byte[] var2, int var3, int var4) throws StageException;

   protected abstract File download(String var1);

   public abstract List list(String var1);

   public abstract void remoteCleanUp(String var1) throws StageException;

   public void localCleanUp(String stagedFile) throws StageException {
      if (this.getDataConfigs().getFileFormat().equals(FileFormat.AVRO)) {
         if (stagedFile == null) {
            try {
               Stream<Path> fileList = Files.list((new File("temporary-files/")).toPath());

               try {
                  fileList.forEach((path) -> {
                     try {
                        Files.delete(path);
                     } catch (IOException var2) {
                        LOG.warn("Failed to remove local temporary file, {}", var2.toString());
                     }

                  });
               } catch (Throwable var6) {
                  if (fileList != null) {
                     try {
                        fileList.close();
                     } catch (Throwable var5) {
                        var6.addSuppressed(var5);
                     }
                  }

                  throw var6;
               }

               if (fileList != null) {
                  fileList.close();
               }
            } catch (IOException var7) {
               LOG.warn("Failed to list local temporary files, {}", var7.toString());
            }
         } else {
            stagedFile = String.format("%s%s", "temporary-files/", stagedFile);
            File purgeFile = new File(stagedFile);
            if (purgeFile.exists() && !purgeFile.delete()) {
               LOG.warn("Failed to delete temporary AVRO file {}", purgeFile.toPath().toAbsolutePath());
            }
         }
      }

   }

   public void purge(String stagedFile) throws StageException {
      this.remoteCleanUp(stagedFile);
   }

   protected Path createTempFile(String prefix) {
      try {
         Path path = Files.createTempFile(prefix, null);
         return path;
      } catch (IOException var4) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_34, new Object[]{var4});
      }
   }
}
