package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.IOUtils;

public class LiveFile {
   private static final int HEAD_LEN = 1024;
   private final Path path;
   private final String headHash;
   private final int headLen;
   private final String iNode;

   public LiveFile(Path path) throws IOException {
      Utils.checkNotNull(path, "path");
      this.path = path.toAbsolutePath();
      if (!this.path.toFile().isFile()) {
         throw new NoSuchFileException(Utils.format("Path '{}' is not a file", new Object[]{this.path}));
      } else {
         BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
         this.headLen = (int)Math.min(1024L, attrs.size());
         this.headHash = this.computeHash(path, this.headLen);
         this.iNode = attrs.fileKey().toString();
      }
   }

   private LiveFile(Path path, String inode, String headHash, int headLen) {
      this.path = path.toAbsolutePath();
      this.iNode = inode;
      this.headHash = headHash;
      this.headLen = headLen;
   }

   String computeHash(Path path, int len) throws IOException {
      byte[] buffer = new byte[len];
      InputStream is = new FileInputStream(path.toFile());

      try {
         IOUtils.readFully(is, buffer);
      } catch (Throwable var9) {
         try {
            is.close();
         } catch (Throwable var7) {
            var9.addSuppressed(var7);
         }

         throw var9;
      }

      is.close();

      try {
         MessageDigest digest = MessageDigest.getInstance("MD5");
         buffer = digest.digest(buffer);
         return Base64.encodeBase64String(buffer);
      } catch (NoSuchAlgorithmException var8) {
         throw new IOException(var8);
      }
   }

   public Path getPath() {
      return this.path;
   }

   public String getINode() {
      return this.iNode;
   }

   public int hashCode() {
      return this.path.hashCode() + this.iNode.hashCode() + this.headHash.hashCode();
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (this == obj) {
         return true;
      } else if (!(obj instanceof LiveFile)) {
         return false;
      } else {
         LiveFile other = (LiveFile)obj;
         return this.path.equals(other.path) && this.iNode.equals(other.iNode) && this.headHash.equals(other.headHash);
      }
   }

   public String toString() {
      return String.format("LiveFile[path=%s, iNode=%s, headHash=%s]", this.path, this.iNode, this.headHash);
   }

   public String serialize() {
      Map map = new LinkedHashMap();
      map.put("path", this.path.toString());
      map.put("headHash", this.headHash);
      map.put("headLen", this.headLen);
      map.put("inode", this.iNode);

      try {
         JsonMapper objectMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
         return objectMapper.writeValueAsString(map);
      } catch (Exception var3) {
         throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var3.toString()}), var3);
      }
   }

   public static LiveFile deserialize(String str) throws IOException {
      Utils.checkNotNull(str, "str");

      try {
         JsonMapper objectMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
         Map map = (Map)objectMapper.readValue(str, Map.class);
         Path path = Paths.get((String)map.get("path"));
         String headHash = map.containsKey("headHash") ? (String)map.get("headHash") : "";
         int headLen = map.containsKey("headLen") ? (Integer)map.get("headLen") : 0;
         String inode = (String)map.get("inode");
         return new LiveFile(path, inode, headHash, headLen);
      } catch (IOException | RuntimeException var7) {
         throw new IllegalArgumentException(Utils.format("Invalid LiveFile serialized string '{}': {}", new Object[]{str, var7.toString()}), var7);
      }
   }

   public LiveFile refresh() throws IOException {
      LiveFile refresh = this;

      boolean changed;
      try {
         BasicFileAttributes attrs = Files.readAttributes(this.path, BasicFileAttributes.class);
         String iNodeCurrent = attrs.fileKey().toString();
         int headLenCurrent = (int)Math.min((long)this.headLen, attrs.size());
         String headHashCurrent = this.computeHash(this.path, headLenCurrent);
         changed = !this.iNode.equals(iNodeCurrent) || !this.headHash.equals(headHashCurrent);
      } catch (NoSuchFileException var12) {
         changed = true;
      }

      if (changed) {
         DirectoryStream directoryStream = Files.newDirectoryStream(this.path.getParent());

         try {
            Iterator var14 = directoryStream.iterator();

            while(var14.hasNext()) {
               Path path = (Path)var14.next();
               if (!Files.isDirectory(path, new LinkOption[0])) {
                  BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
                  String iNode = attrs.fileKey().toString();
                  int headLen = (int)Math.min((long)this.headLen, attrs.size());
                  String headHash = this.computeHash(path, headLen);
                  if (iNode.equals(this.iNode) && headHash.equals(this.headHash)) {
                     if (headLen == 0) {
                        headLen = (int)Math.min(1024L, attrs.size());
                        headHash = this.computeHash(path, headLen);
                     }

                     refresh = new LiveFile(path, iNode, headHash, headLen);
                     break;
                  }
               }
            }
         } catch (Throwable var11) {
            if (directoryStream != null) {
               try {
                  directoryStream.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (directoryStream != null) {
            directoryStream.close();
         }
      }

      return refresh;
   }
}
