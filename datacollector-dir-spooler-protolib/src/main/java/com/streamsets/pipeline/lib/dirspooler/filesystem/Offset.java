package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.util.OffsetUtil;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Offset {
   public static final String VERSION_ONE = "1";
   private static final String OFFSET_SEPARATOR = "::";
   public static final String MINUS_ONE = "-1";
   private static final String ZERO = "0";
   public static final String NULL_FILE = "NULL_FILE_ID-48496481-5dc5-46ce-9c31-3ab3e034730c";
   private static final String POS = "POS";
   private final String file;
   private String fileOffset;

   public Offset(String version, String offsetString) throws StageException {
      if (version.equals("1")) {
         this.file = this.getFileFromSourceOffset(offsetString);
         this.fileOffset = this.getOffsetFromSourceOffset(offsetString);
      } else {
         throw new IllegalArgumentException("mismatch version : " + version);
      }
   }

   public Offset(String version, String file, String offset) throws StageException {
      this.file = file;
      if (!version.equals("1")) {
         throw new IllegalArgumentException("mismatch version : " + version);
      } else {
         try {
            if (offset != null && offset.startsWith("{")) {
               Map map = OffsetUtil.deserializeOffsetMap(offset);
               this.fileOffset = map.get("POS") == null ? "0" : (String)map.get("POS");
            } else {
               this.fileOffset = offset;
            }

         } catch (IOException var5) {
            throw new StageException(Errors.SPOOLDIR_34, new Object[]{var5.getCause(), var5});
         }
      }
   }

   public String getOffsetString() throws StageException {
      Map map = new HashMap();
      map.put("POS", this.getOffset());

      try {
         return OffsetUtil.serializeOffsetMap(map);
      } catch (IOException var3) {
         throw new StageException(Errors.SPOOLDIR_33, new Object[]{var3.toString(), var3});
      }
   }

   public String getOffset() {
      return this.fileOffset != null && this.fileOffset.isEmpty() ? "-1" : this.fileOffset;
   }

   public String getRawFile() {
      return this.file;
   }

   public String getFile() {
      return this.file == null ? "NULL_FILE_ID-48496481-5dc5-46ce-9c31-3ab3e034730c" : this.file;
   }

   @VisibleForTesting
   String getFileFromSourceOffset(String sourceOffset) throws StageException {
      String sourceOffsetFile = null;
      if (sourceOffset != null && sourceOffset.length() > 0) {
         sourceOffsetFile = sourceOffset;
         int separator = sourceOffset.indexOf("::");
         if (separator > -1) {
            sourceOffsetFile = sourceOffset.substring(0, separator);
            if ("NULL_FILE_ID-48496481-5dc5-46ce-9c31-3ab3e034730c".equals(sourceOffsetFile)) {
               sourceOffsetFile = null;
            }
         }
      }

      return sourceOffsetFile;
   }

   @VisibleForTesting
   String getOffsetFromSourceOffset(String sourceOffset) throws StageException {
      String offset = "0";
      if (sourceOffset != null && sourceOffset.length() > 0) {
         int separator = sourceOffset.indexOf("::");
         if (separator > -1) {
            offset = sourceOffset.substring(separator + "::".length());
         }

         if (offset == null || offset.length() < 1) {
            offset = "0";
         }
      }

      return offset;
   }
}
