package com.streamsets.pipeline.stage.origin.httpserver;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.http.HttpReceiver;
import com.streamsets.pipeline.lib.http.HttpReceiverServer;
import com.streamsets.pipeline.lib.httpsource.CredentialValueUserPassBean;
import com.streamsets.pipeline.lib.httpsource.HttpSourceConfigs;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import org.apache.commons.lang.StringUtils;
import org.eclipse.jetty.security.ConstraintMapping;
import org.eclipse.jetty.security.ConstraintSecurityHandler;
import org.eclipse.jetty.security.HashLoginService;
import org.eclipse.jetty.security.SecurityHandler;
import org.eclipse.jetty.security.SpnegoLoginService;
import org.eclipse.jetty.security.UserStore;
import org.eclipse.jetty.security.authentication.BasicAuthenticator;
import org.eclipse.jetty.security.authentication.SpnegoAuthenticator;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.util.security.Constraint;
import org.eclipse.jetty.util.security.Password;

public class HttpReceiverServerPush extends HttpReceiverServer {
   private static final String TARGET_NAME_FIELD_NAME = "_targetName";
   private static final String JAVAX_SECURITY_AUTH_USE_SUBJECT_CREDS_ONLY = "javax.security.auth.useSubjectCredsOnly";
   private static final String JAVA_SECURITY_AUTH_LOGIN_CONFIG = "java.security.auth.login.config";
   private static final String JGSS_ACCEPT = "com.sun.security.jgss.accept {\n     com.sun.security.auth.module.Krb5LoginModule required\n     principal=\"%s\"\n     useKeyTab=true\n     keyTab=\"%s\"\n     storeKey=true\n     debug=true\n     isInitiator=false;\n};";
   private static final String JGSS_INITITATE = "com.sun.security.jgss.initiate {\n     com.sun.security.auth.module.Krb5LoginModule required\n     principal=\"%s\"\n     keyTab=\"%s\"\n     useKeyTab=true\n     storeKey=true\n     debug=true\n     isInitiator=false;\n};";

   public HttpReceiverServerPush(HttpConfigs configs, HttpReceiver receiver, BlockingQueue errorQueue) {
      super(configs, receiver, errorQueue);
   }

   public void addReceiverServlet(Stage.Context context, ServletContextHandler contextHandler) {
      super.addReceiverServlet(context, contextHandler);
      HttpSourceConfigs httpSourceConfigs = (HttpSourceConfigs)this.configs;
      SecurityHandler securityHandler = httpSourceConfigs.spnegoConfigBean.isSpnegoEnabled() ? getSpnegoAuthHandler(httpSourceConfigs, context) : (httpSourceConfigs.tlsConfigBean.isEnabled() ? getBasicAuthHandler(httpSourceConfigs) : null);
      if (securityHandler != null) {
         contextHandler.setSecurityHandler(securityHandler);
      }

   }

   public static SecurityHandler getSpnegoAuthHandler(HttpSourceConfigs httpCourceConf, Stage.Context context) throws StageException {
      String domainRealm = httpCourceConf.getSpnegoConfigBean().getKerberosRealm();
      final String principal = httpCourceConf.getSpnegoConfigBean().getSpnegoPrincipal();
      String keytab = httpCourceConf.getSpnegoConfigBean().getSpnegoKeytabFilePath();
      File f = new File(context.getResourcesDirectory() + "/spnego.conf");

      try {
         PrintWriter pw = new PrintWriter(f);
         pw.println(String.format("com.sun.security.jgss.initiate {\n     com.sun.security.auth.module.Krb5LoginModule required\n     principal=\"%s\"\n     keyTab=\"%s\"\n     useKeyTab=true\n     storeKey=true\n     debug=true\n     isInitiator=false;\n};", principal, keytab) + "\n" + String.format("com.sun.security.jgss.accept {\n     com.sun.security.auth.module.Krb5LoginModule required\n     principal=\"%s\"\n     useKeyTab=true\n     keyTab=\"%s\"\n     storeKey=true\n     debug=true\n     isInitiator=false;\n};", principal, keytab));
         pw.close();
      } catch (IOException var10) {
         throw new StageException(com.streamsets.pipeline.lib.http.Errors.HTTP_36, new Object[]{var10});
      }

      System.setProperty("javax.security.auth.useSubjectCredsOnly", "false");
      System.setProperty("java.security.auth.login.config", context.getResourcesDirectory() + "/spnego.conf");
      Constraint constraint = new Constraint();
      constraint.setName("SPNEGO");
      constraint.setRoles(new String[]{domainRealm});
      constraint.setAuthenticate(true);
      ConstraintMapping cm = new ConstraintMapping();
      cm.setConstraint(constraint);
      cm.setPathSpec("/*");
      SpnegoLoginService loginService = new SpnegoLoginService() {
         protected void doStart() throws Exception {
            Field targetNameField = SpnegoLoginService.class.getDeclaredField("_targetName");
            targetNameField.setAccessible(true);
            targetNameField.set(this, principal);
         }
      };
      loginService.setName(domainRealm);
      ConstraintSecurityHandler csh = new ConstraintSecurityHandler();
      csh.setAuthenticator(new SpnegoAuthenticator());
      csh.setLoginService(loginService);
      csh.setConstraintMappings(new ConstraintMapping[]{cm});
      csh.setRealmName(domainRealm);
      return csh;
   }

   public static SecurityHandler getBasicAuthHandler(HttpSourceConfigs httpCourceConf) {
      List basicAuthUsers = httpCourceConf.getBasicAuthUsers();
      HashLoginService loginService = new HashLoginService();
      UserStore userStore = new UserStore();
      boolean empty = true;
      Iterator var5 = basicAuthUsers.iterator();

      while(var5.hasNext()) {
         CredentialValueUserPassBean userPassBean = (CredentialValueUserPassBean)var5.next();
         String username = userPassBean.getUsername();
         String password = userPassBean.get();
         if (StringUtils.isNotEmpty(username) && StringUtils.isNotEmpty(password)) {
            userStore.addUser(username, new Password(password), new String[]{"sdc"});
            empty = false;
         }
      }

      if (empty) {
         return null;
      } else {
         loginService.setUserStore(userStore);
         Constraint constraint = new Constraint("BASIC", "sdc");
         constraint.setAuthenticate(true);
         ConstraintMapping mapping = new ConstraintMapping();
         mapping.setConstraint(constraint);
         mapping.setPathSpec("/*");
         ConstraintSecurityHandler handler = new ConstraintSecurityHandler();
         handler.setAuthenticator(new BasicAuthenticator());
         handler.addConstraintMapping(mapping);
         handler.setLoginService(loginService);
         return handler;
      }
   }
}
