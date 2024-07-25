package com.streamsets.datacollector.util.system;

public enum SystemProperties {
   OS_NAME("os.name"),
   OS_VERSION("os.version"),
   JAVA_VERSION("java.version"),
   JAVA_VM_VERSION("java.vm.version");

   private final String keyProperty;

   private SystemProperties(String keyProperty) {
      this.keyProperty = keyProperty;
   }

   public String getKeyProperty() {
      return this.keyProperty;
   }

   // $FF: synthetic method
   private static SystemProperties[] $values() {
      return new SystemProperties[]{OS_NAME, OS_VERSION, JAVA_VERSION, JAVA_VM_VERSION};
   }
}
