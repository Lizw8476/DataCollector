package com.streamsets.pipeline.lib.jms.config;

import java.util.Properties;
import javax.naming.InitialContext;
import javax.naming.NamingException;

public class InitialContextFactory {
   public InitialContext create(Properties properties) throws NamingException {
      return new InitialContext(properties);
   }
}
