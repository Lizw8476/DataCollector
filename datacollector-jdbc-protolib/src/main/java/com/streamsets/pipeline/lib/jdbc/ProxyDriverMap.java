package com.streamsets.pipeline.lib.jdbc;

import java.sql.Driver;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public enum ProxyDriverMap {
   POSTGRES_SQL("jdbc:postgresql:", new PostgresSQLDriverWrapper()),
   AURORA_POSTGRES_SQL("jdbc:postgresql:aws:", new AuroraPostgresSQLDriverWrapper());

   private final String prefix;
   private final Driver driver;
   private static final Map map = new HashMap();

   private ProxyDriverMap(String prefix, Driver driver) {
      this.prefix = prefix;
      this.driver = driver;
   }

   public String getPrefix() {
      return this.prefix;
   }

   public Driver getDriver() {
      return this.driver;
   }

   public static Driver proxy(String url, Properties properties) throws SQLException {
      Driver driver = null;
      ProxyDriverMap[] var3 = values();
      int var4 = var3.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         ProxyDriverMap proxyDriver = var3[var5];
         if (proxyDriver.getDriver().acceptsURL(url)) {
            driver = proxyDriver.getDriver();
            break;
         }
      }

      return driver;
   }

   // $FF: synthetic method
   private static ProxyDriverMap[] $values() {
      return new ProxyDriverMap[]{POSTGRES_SQL, AURORA_POSTGRES_SQL};
   }

   static {
      ProxyDriverMap[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         ProxyDriverMap driver = var0[var2];
         map.put(driver.getPrefix(), driver.getDriver());
      }

   }
}
