package com.streamsets.pipeline.stage.destination.hdfs.util;

import org.apache.hadoop.fs.permission.FsPermission;

public class HdfsUtils {
   public static FsPermission parseFsPermission(String permissions) throws IllegalArgumentException {
      try {
         return new FsPermission(permissions);
      } catch (IllegalArgumentException var2) {
         if (permissions.length() == 9) {
            permissions = "-" + permissions;
         }

         return FsPermission.valueOf(permissions);
      }
   }
}
