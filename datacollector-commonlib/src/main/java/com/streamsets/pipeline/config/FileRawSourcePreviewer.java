package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.RawSourcePreviewer;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;

public class FileRawSourcePreviewer implements RawSourcePreviewer {
   private String mimeType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "File Path",
      description = "The full path of the file"
   )
   public String fileName;

   public InputStream preview(int maxLength) {
      try {
         InputStream in = new FileInputStream(this.fileName);
         return in;
      } catch (FileNotFoundException var4) {
         throw new RuntimeException(var4);
      }
   }

   public String getMimeType() {
      return this.mimeType;
   }

   public void setMimeType(String mimeType) {
      this.mimeType = mimeType;
   }
}
