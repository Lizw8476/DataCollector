package com.streamsets.datacollector.security;

import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.zookeeper.server.util.KerberosUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HadoopSecurityUtil {
   private static final Logger LOG = LoggerFactory.getLogger(HadoopSecurityUtil.class);

   public static UserGroupInformation getLoginUser(Configuration hdfsConfiguration) throws IOException {
      return LoginUgiProviderFactory.getLoginUgiProvider().getLoginUgi(hdfsConfiguration);
   }

   public static String getDefaultRealm() throws ReflectiveOperationException {
      return KerberosUtil.getDefaultRealm();
   }

   public static UserGroupInformation getProxyUser(String user, Stage.Context context, UserGroupInformation loginUser, List issues, String configGroup, String configName) {
      if (LOG.isDebugEnabled()) {
         LOG.debug("getProxyUser called with user={}, loginUser={}", user, loginUser.toString());
      }

      String currentUser = getCurrentUser(context);
      if (LOG.isDebugEnabled()) {
         LOG.debug("currentUser calculated as {}", currentUser);
      }

      try {
         return getProxyUser(user, currentUser, context.getConfiguration(), loginUser);
      } catch (IllegalImpersonationException var8) {
         LOG.error("{} when {} attempted to impersonate {} (login user: {}): {}", new Object[]{var8.getClass().getSimpleName(), currentUser, user, loginUser.getUserName(), var8.getMessage(), var8});
         issues.add(context.createConfigIssue(configGroup, configName, Errors.HADOOP_00001, new Object[0]));
         return null;
      }
   }

   private static String getCurrentUser(Stage.Context context) {
      return context != null && context.getUserContext() != null ? context.getUserContext().getAliasName() : null;
   }

   public static UserGroupInformation getProxyUser(String requestedUser, String currentUser, com.streamsets.pipeline.api.Configuration configuration, UserGroupInformation loginUser) throws IllegalImpersonationException {
      if (LOG.isDebugEnabled()) {
         LOG.debug("getProxyUser called with requestedUser={}, currentUser={}, loginUser={}", new Object[]{requestedUser, currentUser, loginUser.toString()});
      }

      boolean alwaysImpersonate = configuration.get("hadoop.always.impersonate.current.user", false);
      if (LOG.isDebugEnabled()) {
         LOG.debug("alwaysImpersonate calculated as {}", alwaysImpersonate);
      }

      if (alwaysImpersonate) {
         if (!StringUtils.isEmpty(requestedUser)) {
            throw new IllegalImpersonationException(requestedUser, currentUser);
         }

         requestedUser = currentUser;
      }

      if (StringUtils.isEmpty(requestedUser)) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("requestedUser was empty, thus returning the login UGI of {}", loginUser);
         }

         return loginUser;
      } else {
         boolean lowerCase = configuration.get("hadoop.always.lowercase.user", false);
         if (LOG.isDebugEnabled()) {
            LOG.debug("lowerCase calculated as {}", lowerCase);
         }

         if (lowerCase) {
            requestedUser = requestedUser.toLowerCase();
         }

         if (LOG.isDebugEnabled()) {
            LOG.debug("About to create proxy user for requestedUser={}, loginUser={}", requestedUser, loginUser);
         }

         return UserGroupInformation.createProxyUser(requestedUser, loginUser);
      }
   }
}
