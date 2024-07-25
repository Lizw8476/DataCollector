package com.streamsets.pipeline.stage.processor.kaitai;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.apache.commons.io.FileUtils;

public class KsyDefinitionFiles {
   private static final ConcurrentMap ksyDefintionFileMap = new ConcurrentHashMap();

   private KsyDefinitionFiles(String ksyDefintion) {
   }

   static synchronized File getksyFile(String ksyDefinition) {
      File ksyFile = (File)ksyDefintionFileMap.computeIfAbsent(ksyDefinition, (k) -> {
         try {
            return convertDefintionToFile(k);
         } catch (IOException var3) {
            throw new StageException(Errors.KAITAI_08, new Object[]{var3, ksyDefinition});
         }
      });
      if (!ksyFile.exists()) {
         ksyFile = updateFile(ksyDefinition);
      }

      return ksyFile;
   }

   private static File convertDefintionToFile(String ksyDefinition) throws IOException {
      File ksyFile = new File(Utils.SYSTEM_TEMP_FOLDER.getAbsolutePath() + Utils.PATH_SEPARATOR + Utils.KAITAI_FOLDER + Utils.PATH_SEPARATOR + UUID.randomUUID() + "." + Utils.KAITAI_FILE_EXTENSION);
      FileUtils.writeStringToFile(ksyFile, ksyDefinition, StandardCharsets.UTF_8);
      return ksyFile;
   }

   private static File updateFile(String ksyDefinition) {
      try {
         File ksyFile = convertDefintionToFile(ksyDefinition);
         ksyDefintionFileMap.put(ksyDefinition, ksyFile);
         return ksyFile;
      } catch (IOException var2) {
         throw new StageException(Errors.KAITAI_08, new Object[]{var2, ksyDefinition});
      }
   }

   public static Set getAllKsyFiles() {
      return ImmutableSet.copyOf(ksyDefintionFileMap.values());
   }
}
