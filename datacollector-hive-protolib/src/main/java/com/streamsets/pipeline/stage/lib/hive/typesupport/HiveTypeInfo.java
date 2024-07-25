package com.streamsets.pipeline.stage.lib.hive.typesupport;

public class HiveTypeInfo {
   HiveType hiveType;
   String comment;

   HiveTypeInfo(HiveType hiveType, String comment) {
      this.hiveType = hiveType;
      this.comment = comment;
   }

   public HiveType getHiveType() {
      return this.hiveType;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         HiveTypeInfo that = (HiveTypeInfo)o;
         return this.hiveType == that.hiveType;
      } else {
         return false;
      }
   }

   public String getComment() {
      return this.comment;
   }

   public int hashCode() {
      return this.hiveType.hashCode();
   }

   public String toString() {
      return this.hiveType.name();
   }
}
