package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.lib.io.LiveFile;
import java.io.IOException;
import java.nio.file.Files;

public final class FileContextProviderUtil {
   private FileContextProviderUtil() {
   }

   public static long getLongOffsetFromFileOffset(String fileOffset) {
      String offsetString = fileOffset.split("::")[0];
      return offsetString.isEmpty() ? 0L : Long.parseLong(offsetString);
   }

   private static LiveFile getLiveFileFromFileOffset(String fileOffset) throws IOException {
      String liveFileSerializedString = fileOffset.split("::")[1];
      return LiveFile.deserialize(liveFileSerializedString).refresh();
   }

   public static LiveFile getRefreshedLiveFileFromFileOffset(String fileOffset) throws IOException {
      return getLiveFileFromFileOffset(fileOffset).refresh();
   }

   public static long getOffsetLagForFile(String fileOffsetString) throws IOException {
      long offset = getLongOffsetFromFileOffset(fileOffsetString);
      LiveFile file = getRefreshedLiveFileFromFileOffset(fileOffsetString);
      long fileSizeInBytes = Files.size(file.getPath().toAbsolutePath());
      return fileSizeInBytes - offset;
   }

   public static String createFileOffsetString(long offset, LiveFile liveFile) {
      return Long.toString(offset) + "::" + liveFile.serialize();
   }
}
