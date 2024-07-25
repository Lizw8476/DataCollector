package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public abstract class JdbcBaseUpgrader implements StageUpgrader {
   private final List configsToRemove = new ArrayList();
   private final List configsToAdd = new ArrayList();

   private void moveConfigToHikariBean(Config config) {
      this.configsToRemove.add(config);
      this.configsToAdd.add(new Config("hikariConfigBean." + config.getName(), config.getValue()));
   }

   protected void upgradeToConfigBeanV1(List configs) {
      Iterator var2 = configs.iterator();

      while(var2.hasNext()) {
         Config config = (Config)var2.next();
         switch (config.getName()) {
            case "connectionString":
            case "useCredentials":
            case "username":
            case "password":
            case "driverProperties":
            case "driverClassName":
            case "connectionTestQuery":
               this.moveConfigToHikariBean(config);
         }
      }

      configs.removeAll(this.configsToRemove);
      configs.addAll(this.configsToAdd);
      configs.add(new Config("hikariConfigBean.maximumPoolSize", 1));
      configs.add(new Config("hikariConfigBean.minIdle", 1));
      configs.add(new Config("hikariConfigBean.connectionTimeout", 30));
      configs.add(new Config("hikariConfigBean.idleTimeout", 600));
      configs.add(new Config("hikariConfigBean.maxLifetime", 1800));
      configs.add(new Config("hikariConfigBean.readOnly", true));
   }
}
