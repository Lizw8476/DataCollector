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

public class DefaultLoginUgiProvider extends LoginUgiProvider {
   private static final Logger LOG = LoggerFactory.getLogger(DefaultLoginUgiProvider.class);

   public UserGroupInformation getLoginUgi(Configuration hdfsConfiguration) throws IOException {
      AccessControlContext accessContext = AccessController.getContext();
      Subject subject = Subject.getSubject(accessContext);
      HadoopConfigurationUtils.configureHadoopTreatSubjectExternal(hdfsConfiguration);
      UserGroupInformation.setConfiguration(hdfsConfiguration);
      UserGroupInformation loginUgi;
      if (UserGroupInformation.isSecurityEnabled()) {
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
