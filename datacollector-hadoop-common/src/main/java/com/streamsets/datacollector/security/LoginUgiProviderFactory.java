package com.streamsets.datacollector.security;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.ServiceLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class LoginUgiProviderFactory {
   private static final Logger LOG = LoggerFactory.getLogger(LoginUgiProviderFactory.class);
   private static final LoginUgiProvider defaultLoginUgiProvider = new DefaultLoginUgiProvider();
   private static LoginUgiProviderFactory loginUgiProviderFactory;
   private static ServiceLoader loginUgiProviderFactoryServiceLoader = ServiceLoader.load(LoginUgiProviderFactory.class);

   public abstract LoginUgiProvider createLoginUgiProvider();

   public static LoginUgiProvider getLoginUgiProvider() {
      return loginUgiProviderFactory.createLoginUgiProvider();
   }

   private static LoginUgiProviderFactory getDefaultLoginUgiProviderFactory() {
      return new LoginUgiProviderFactory() {
         public LoginUgiProvider createLoginUgiProvider() {
            return LoginUgiProviderFactory.defaultLoginUgiProvider;
         }
      };
   }

   static {
      int serviceCount = 0;

      for(Iterator var1 = loginUgiProviderFactoryServiceLoader.iterator(); var1.hasNext(); ++serviceCount) {
         LoginUgiProviderFactory bean = (LoginUgiProviderFactory)var1.next();
         loginUgiProviderFactory = bean;
      }

      if (loginUgiProviderFactory == null) {
         LOG.warn("Could not find implementation of LoginUgiProviderFactory. Using default implementation meant for Apache Hadoop.");
         loginUgiProviderFactory = getDefaultLoginUgiProviderFactory();
      } else if (serviceCount != 1) {
         throw new RuntimeException(Utils.format("Unexpected number of LoginUgiProviderFactory : {} instead of 1", new Object[]{serviceCount}));
      }

   }
}
