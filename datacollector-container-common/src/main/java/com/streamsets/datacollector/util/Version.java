package com.streamsets.datacollector.util;

import java.util.Arrays;

public class Version {
   private int[] versions;

   public Version(String version) {
      String[] parts = version.split("-");
      version = parts[0];
      this.versions = Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
   }

   public int getMajor() {
      return this.getVersionPosition(0);
   }

   public int getMinor() {
      return this.getVersionPosition(1);
   }

   public int getBugfix() {
      return this.getVersionPosition(2);
   }

   public boolean isEqual(String other) {
      return this.isEqual(new Version(other));
   }

   public boolean isEqual(Version other) {
      return this.compare(other) == 0;
   }

   public boolean isGreaterOrEqualTo(String other) {
      return this.isGreaterOrEqualTo(new Version(other));
   }

   public boolean isGreaterOrEqualTo(Version other) {
      return this.compare(other) >= 0;
   }

   public boolean isGreaterThan(String other) {
      return this.isGreaterThan(new Version(other));
   }

   public boolean isGreaterThan(Version other) {
      return this.compare(other) > 0;
   }

   public boolean isLessOrEqualTo(String other) {
      return this.isLessOrEqualTo(new Version(other));
   }

   public boolean isLessOrEqualTo(Version other) {
      return this.compare(other) <= 0;
   }

   public boolean isLessThan(String other) {
      return this.isLessThan(new Version(other));
   }

   public boolean isLessThan(Version other) {
      return this.compare(other) < 0;
   }

   private int getVersionPosition(int index) {
      return index < this.versions.length ? this.versions[index] : 0;
   }

   public int compare(Version other) {
      int maxParts = Math.max(this.versions.length, other.versions.length);

      for(int i = 0; i < maxParts; ++i) {
         int eq = this.getVersionPosition(i) - other.getVersionPosition(i);
         if (eq != 0) {
            if (eq > 0) {
               return 1;
            }

            return -1;
         }
      }

      return 0;
   }
}
