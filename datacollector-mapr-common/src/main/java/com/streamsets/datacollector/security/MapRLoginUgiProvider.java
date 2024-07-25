package com.streamsets.datacollector.security;

import com.streamsets.datacollector.stage.HadoopConfigurationUtils;
import java.io.IOException;
import java.security.AccessControlContext;
import java.security.AccessController;
import javax.security.auth.Subject;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.security.UserGroupInformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapRLoginUgiProvider extends LoginUgiProvider {
   private static final Logger LOG = LoggerFactory.getLogger(MapRLoginUgiProvider.class);
   public static final String MAPR_USERNAME_PASSWORD_SECURITY_ENABLED_KEY = "maprlogin.password.enabled";
   public static final String MAPR_USERNAME_PASSWORD_SECURITY_ENABLED_DEFAULT = "false";

   public UserGroupInformation getLoginUgi(Configuration hdfsConfiguration) throws IOException {
      String maprLoginEnabled = System.getProperty("maprlogin.password.enabled", "false");
      boolean isMapRLogin = Boolean.parseBoolean(maprLoginEnabled);
      AccessControlContext accessControlContext = AccessController.getContext();
      Subject subject = Subject.getSubject(accessControlContext);
      HadoopConfigurationUtils.configureHadoopTreatSubjectExternal(hdfsConfiguration);
      UserGroupInformation.setConfiguration(hdfsConfiguration);
      UserGroupInformation loginUgi;
      if (UserGroupInformation.isSecurityEnabled() && !isMapRLogin) {
         loginUgi = UserGroupInformation.getUGIFromSubject(subject);
      } else {
         UserGroupInformation.loginUserFromSubject(subject);
         loginUgi = UserGroupInformation.getLoginUser();
      }

      if (LOG.isDebugEnabled()) {
         LOG.debug("Subject = {}, Principals = {}, Login UGI = {}", new Object[]{subject, subject == null ? "null" : subject.getPrincipals(), loginUgi});
      }

      return loginUgi;
   }
}
