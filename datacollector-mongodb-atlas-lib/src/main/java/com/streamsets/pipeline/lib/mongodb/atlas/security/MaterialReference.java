package com.streamsets.pipeline.lib.mongodb.atlas.security;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.stream.Collectors;
import org.apache.commons.io.IOUtils;

public class MaterialReference {
   private String materialAsString = null;
   private Path materialPath = null;
   private final boolean usePath;

   protected MaterialReference(String material) {
      this.materialAsString = material;
      this.usePath = false;
   }

   protected MaterialReference(Path materialPath) {
      this.materialPath = materialPath;
      this.usePath = true;
   }

   protected BufferedInputStream getStream() throws IOException {
      return this.usePath ? new BufferedInputStream(Files.newInputStream(this.materialPath, StandardOpenOption.READ)) : new BufferedInputStream(IOUtils.toInputStream(this.materialAsString, StandardCharsets.UTF_8));
   }

   public String toString() {
      String ret;
      if (this.usePath) {
         try {
            ret = (String)(new BufferedReader(new InputStreamReader(this.getStream()))).lines().collect(Collectors.joining(System.lineSeparator()));
         } catch (IOException var3) {
            ret = "";
         }
      } else {
         ret = this.materialAsString;
      }

      return ret;
   }
}
